package com.example.sdeam.service;

import com.example.sdeam.dto.PageDTO;
import com.example.sdeam.entity.OrderItemComponent;
import com.example.sdeam.entity.Payment;
import com.example.sdeam.dto.Trade.*;
import com.example.sdeam.mapper.TradeMapper;
import com.example.sdeam.mapper.UserMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class TradeService {
    private final TradeMapper db;
    private final UserMapper users;
    private final FriendService friends;
    private final NotificationService notifications;

    public TradeService(TradeMapper db, UserMapper users, FriendService friends, NotificationService notifications) {
        this.db = db;
        this.users = users;
        this.friends = friends;
        this.notifications = notifications;
    }

    private static void check(boolean ok, String reason) {
        if (!ok) throw new ResponseStatusException(HttpStatus.CONFLICT, reason);
    }

    private static void input(boolean ok, String reason) {
        if (!ok) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
    }

    private static <T> T found(T object) {
        if (object == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "未找到该记录");
        return object;
    }

    private Set<Integer> actors(int buyer, List<Line> lines) {
        var ids = new TreeSet<Integer>();
        ids.add(buyer);
        for (var line : lines) if (line.recipientId != null) ids.add(line.recipientId);
        return ids;
    }

    private void lock(Set<Integer> ids) {
        for (int id : new TreeSet<>(ids)) found(users.lockById(id));
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private String quote(int buyer, Line line) {
        var parts = db.parts(line.productId);
        boolean gift = "GIFT".equals(line.purchaseType);
        Integer target = gift ? line.recipientId : Integer.valueOf(buyer);
        String issue = null;
        if (!"ON_SALE".equals(line.status)) issue = "商品已下架";
        if (gift && target != null && (target == buyer || !friends.isFriend(buyer,target))) issue = "请选择当前好友";
        line.owned = !parts.isEmpty() && parts.stream().allMatch(p -> db.owns(buyer,p.productId));
        line.originalPrice = BigDecimal.ZERO;
        line.finalPrice = money(BigDecimal.ZERO);
        var included = new ArrayList<Part>();
        for (var part : parts) {
            if (target != null && db.owns(target,part.productId)) continue;
            if (!"ON_SALE".equals(part.status) || part.originalPrice == null) {
                issue = "组成商品已失效";
                if (part.originalPrice == null) continue;
            }
            if (target != null && db.reserved(target,part.productId)) issue = "接收账户已有相同的待领取礼物";
            part.discountRate = line.discountRate;
            line.originalPrice = line.originalPrice.add(part.originalPrice);
            // 对累计金额舍入后求差，每一分都能追溯到固定顺序的一件商品。
            var subtotal = money(line.originalPrice.multiply(BigDecimal.ONE.subtract(line.discountRate)));
            part.finalPrice = subtotal.subtract(line.finalPrice);
            line.finalPrice = subtotal;
            included.add(part);
        }
        line.components = included;
        if (included.isEmpty() && issue == null) issue = "没有可购买的商品，接收账户可能已全部拥有";
        return issue;
    }

    private void validateSelection(Selection selection) {
        input(selection != null && ("SELF".equals(selection.purchaseType()) || "GIFT".equals(selection.purchaseType())), "请选择自购或礼物");
    }

    public void add(int user, Selection selection) {
        input(selection != null && selection.productId() != null && selection.productId() > 0, "商品编号无效");
        String type = selection.purchaseType();
        if (type != null) validateSelection(selection);
        Integer target = "GIFT".equals(type) ? selection.recipientId() : null;
        var ids = new TreeSet<>(Set.of(user));
        if (target != null) ids.add(target);
        lock(ids);
        var parts = db.parts(selection.productId());
        check(!parts.isEmpty(), "商品不存在或缺少组成商品");
        if (type == null) {
            var missing = parts.stream().filter(part -> !db.owns(user, part.productId)).toList();
            boolean selfBlocked = missing.isEmpty() || missing.stream().anyMatch(part -> db.reserved(user, part.productId));
            type = selfBlocked ? "GIFT" : "SELF";
        }
        db.ensureCart(user);
        check(db.add(user, selection.productId(), type, target) == 1, "购物车不存在");
        checkLine(user, db.cart(user).stream().filter(i -> i.productId.equals(selection.productId())).findFirst().orElseThrow());
    }

    private void checkLine(int user, Line line) {
        var reason = quote(user,line);
        check(reason == null,reason);
    }

    public void change(int user, int item, Selection selection) {
        validateSelection(selection);
        Integer target = "GIFT".equals(selection.purchaseType()) ? selection.recipientId() : null;
        var ids = new TreeSet<>(Set.of(user));
        if (target != null) ids.add(target);
        lock(ids);
        check(db.change(user,item,selection.purchaseType(),target)==1,"购物项不存在");
        checkLine(user,db.cart(user).stream().filter(i->i.cartItemId==item).findFirst().orElseThrow());
    }

    public void remove(int user, Integer item) {
        lock(Set.of(user));
        int count=db.remove(user,item);
        check(item==null || count==1,"购物项不存在");
    }

    @Transactional(readOnly=true)
    public Cart cart(int user, boolean strict) {
        var items=db.cart(user);
        if (strict) check(!items.isEmpty(),"购物车为空");
        var total=money(BigDecimal.ZERO);
        var token=new StringBuilder().append(user);
        var targets=new HashSet<String>();
        for (var item:items) {
            item.problem=quote(user,item);
            if (strict) {
                check(item.problem==null,item.problem);
                check(!"GIFT".equals(item.purchaseType) || item.recipientId!=null,"请先为每份礼物选择好友");
            }
            token.append('|').append(item.cartItemId).append(':').append(item.productId).append(':').append(item.purchaseType).append(':').append(item.recipientId);
            for (var part:item.components) {
                String key=(item.recipientId==null ? user : item.recipientId)+":"+part.productId;
                if (strict) check(targets.add(key),"同一接收者的商品重复，请调整购物车");
                token.append('/').append(part.productId).append(':').append(part.originalPrice).append(':').append(part.discountRate).append(':').append(part.finalPrice);
            }
            total=total.add(item.finalPrice);
        }
        try {
            var hash=MessageDigest.getInstance("SHA-256").digest(token.toString().getBytes(StandardCharsets.UTF_8));
            return new Cart(items,total,HexFormat.of().formatHex(hash),db.pending(user));
        } catch(NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    public Receipt create(int user, Confirmation confirmation) {
        input(confirmation!=null && confirmation.requestKey()!=null && confirmation.requestKey().matches("[A-Za-z0-9-]{16,64}"),"无效的结算请求编号");
        input("WECHAT".equals(confirmation.paymentMethod()) || "ALIPAY".equals(confirmation.paymentMethod()),"请选择支付方式");
        var actors=actors(user,db.cart(user));
        lock(actors);
        var existing=db.retry(user,confirmation.requestKey());
        if (existing!=null) return detail(user,existing);
        var preview=cart(user,true);
        check(actors.containsAll(actors(user,preview.items())) && preview.snapshot().equals(confirmation.snapshot()),"购物车、价格或资格已变化，请重新确认");
        var old=preview.pendingOrderId();
        if (old!=null) close(old,false);
        var order=new Receipt();
        order.userId=user;
        order.totalAmount=preview.totalAmount();
        db.newOrder(order,confirmation.requestKey());
        for (var item:preview.items()) {
            db.newItem(order.orderId,item);
            for (var part:item.components) {
                db.newPart(new OrderItemComponent(null,item.orderItemId,part.productId,
                        part.originalPrice,part.discountRate,part.finalPrice));
            }
        }
        var payment=new Payment();
        payment.setOrderId(order.orderId);
        payment.setAmount(order.totalAmount);
        payment.setPaymentMethod(confirmation.paymentMethod());
        db.newPayment(payment);
        db.history(order.orderId,"PENDING_PAYMENT");
        db.remove(user,null);
        if (old!=null) db.restore(user,old);
        return detail(user,order.orderId);
    }

    private void close(int order,boolean paid) {
        String state=paid ? "PAID" : "CANCELLED";
        check(db.transition(order,state)==1,"订单状态已变化");
        check(db.finishPayment(order,paid)==1,"支付记录异常");
        db.history(order,state);
    }

    public void cancel(int user,int id) {
        lock(Set.of(user));
        var order=found(db.receipt(user,id));
        if ("CANCELLED".equals(order.status)) return;
        check("PENDING_PAYMENT".equals(order.status),"只能取消待支付订单");
        close(id,false);
        db.ensureCart(user);
        db.restore(user,id);
    }

    public void expire(int user,int id) {
        lock(Set.of(user));
        var order=db.receipt(user,id);
        if (order!=null && "PENDING_PAYMENT".equals(order.status) && order.remainingSeconds==0) cancel(user,id);
    }

    public Receipt pay(int user,int id) {
        found(db.receipt(user,id));
        lock(actors(user,db.items(id)));
        var order=detail(user,id);
        if ("PAID".equals(order.status)) return order;
        check("PENDING_PAYMENT".equals(order.status),"订单已取消");
        if (order.remainingSeconds==0) {
            cancel(user,id);
            return detail(user,id);
        }
        // 时间线先记录付款，再发放权益；后续任一校验或写入失败会一起回滚。
        close(id,true);
        for (var item:order.items) {
            boolean gift="GIFT".equals(item.purchaseType);
            Integer target=gift ? item.recipientId : Integer.valueOf(user);
            check(target!=null && (!gift || friends.isFriend(user,target)),"好友关系变化，请取消后重新结算");
            check("ON_SALE".equals(item.status) && !item.components.isEmpty(),"商品已失效或历史成交信息不完整");
            for (var part:item.components) {
                check("ON_SALE".equals(part.status) && !db.owns(target,part.productId) && !db.reserved(target,part.productId),"商品或购买资格已变化，请取消后重新结算");
            }
            if (gift) {
                var present=new Present();
                present.orderItemId=item.orderItemId;
                db.sendGift(present);
                notifications.createNotification(user,target,"GIFT_RECEIVED",present.giftId,"收到游戏礼物："+item.name);
            } else db.grant(user,item.orderItemId);
        }
        return detail(user,id);
    }

    @Transactional(readOnly=true)
    public Receipt detail(int user,int id) {
        var order=found(db.receipt(user,id));
        order.items=db.items(id);
        for (var item:order.items) {
            item.components=db.snapshots(item.orderItemId);
            item.refunds=db.refunds(item.orderItemId);
        }
        return order;
    }

    @Transactional(readOnly=true)
    public PageDTO<Receipt> orders(int user,String filter,int page,int size) {
        input(Set.of("ALL","PENDING_PAYMENT","PAID").contains(filter),"订单分类无效");
        size=PageDTO.size(size);
        return PageDTO.of(db.orders(user,filter,size,PageDTO.offset(page,size)),db.orderCount(user,filter),page,size);
    }

    public void respond(int user,int giftId,boolean accept) {
        var candidate=found(db.gift(user,giftId));
        lock(new TreeSet<>(List.of(user,candidate.senderId)));
        var gift=found(db.gift(user,giftId));
        var status=accept ? "ACCEPTED" : "DECLINED";
        if (status.equals(gift.status)) return;
        check("PENDING".equals(gift.status),"礼物已处理");
        var parts=db.snapshots(gift.orderItemId);
        check(!parts.isEmpty(),"缺少历史成交分项");
        if (accept) {
            for (var part:parts) check(!db.owns(user,part.productId),"已拥有礼物中的商品");
            db.grant(user,gift.orderItemId);
        } else {
            for (var part:parts) db.refund(part.componentId,"礼物拒收");
        }
        check(db.respond(giftId,status)==1,"礼物状态已变化");
    }

    public Holding holding(int user,int id) {
        return found(db.holdings(user,id).stream().findFirst().orElse(null));
    }

    public void refund(int user,int libraryId) {
        lock(Set.of(user));
        var holding=holding(user,libraryId);
        check(holding.refundProblem==null,holding.refundProblem);
        db.refund(holding.componentId,"游戏库退款");
        check(db.revoke(user,libraryId)==1,"游戏拥有记录已变化");
    }
}
