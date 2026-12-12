package com.example.sdeam.mapper;

import com.example.sdeam.dto.Trade.*;
import com.example.sdeam.entity.OrderItemComponent;
import com.example.sdeam.entity.Payment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface TradeMapper {
    List<Line> cart(@Param("user") int user);
    List<Part> parts(@Param("product") int product);
    boolean owns(@Param("user") int user, @Param("product") int product);
    boolean reserved(@Param("user") int user, @Param("product") int product);
    int ensureCart(@Param("user") int user);
    int add(@Param("user") int user, @Param("product") int product, @Param("type") String type, @Param("recipient") Integer recipient);
    int change(@Param("user") int user, @Param("item") int item, @Param("type") String type, @Param("recipient") Integer recipient);
    int remove(@Param("user") int user, @Param("item") Integer item);
    Integer pending(@Param("user") int user);
    Integer retry(@Param("user") int user, @Param("key") String key);
    int newOrder(@Param("order") Receipt order, @Param("key") String key);
    int newItem(@Param("order") int order, @Param("item") Line item);
    int newPart(OrderItemComponent snapshot);
    int newPayment(Payment payment);
    int history(@Param("order") int order, @Param("status") String status);
    int transition(@Param("order") int order, @Param("status") String status);
    int finishPayment(@Param("order") int order, @Param("paid") boolean paid);
    int restore(@Param("user") int user, @Param("order") int order);
    Receipt receipt(@Param("user") int user, @Param("order") int order);
    List<Receipt> orders(@Param("user") int user, @Param("filter") String filter, @Param("size") int size, @Param("offset") long offset);
    long orderCount(@Param("user") int user, @Param("filter") String filter);
    List<Receipt> expired();
    List<Line> items(@Param("order") int order);
    List<com.example.sdeam.entity.Refund> refunds(@Param("item") int item);
    List<Part> snapshots(@Param("item") int item);
    int grant(@Param("user") int user, @Param("item") int item);
    int sendGift(@Param("gift") Present gift);
    Present gift(@Param("user") int user, @Param("id") int id);
    List<Present> gifts(@Param("user") int user);
    int respond(@Param("id") int id, @Param("status") String status);
    int refund(@Param("component") int component, @Param("reason") String reason);
    int revoke(@Param("user") int user, @Param("id") int id);
    List<Holding> holdings(@Param("user") int user, @Param("id") Integer id);
}
