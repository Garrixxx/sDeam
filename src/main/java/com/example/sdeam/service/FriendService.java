package com.example.sdeam.service;
import com.example.sdeam.entity.Friendship;
import com.example.sdeam.dto.*;
import com.example.sdeam.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@Service public class FriendService {
    private final UserMapper users; private final FriendMapper friends; private final NotificationService notifications;
    public FriendService(UserMapper users,FriendMapper friends,NotificationService notifications) { this.users=users;this.friends=friends;this.notifications=notifications; }
    // 对同一用户对的写操作按固定顺序锁用户行，空关系也能串行；数据库另有无向用户对唯一键。
    private void lockPair(Integer a,Integer b) {
        UserService.require(a!=null && b!=null && a>0 && b>0 && !a.equals(b),"不能添加自己或无效用户");
        var first=users.lockById(Math.min(a,b));var second=users.lockById(Math.max(a,b));
        if(first==null || second==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"用户不存在");
    }
    @Transactional public Friendship request(Integer sender,Integer receiver) {
        lockPair(sender,receiver);var previous=friends.findPair(sender,receiver);
        if(previous!=null) {
            if(!"REJECTED".equals(previous.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"已有待处理申请或已是好友");
            friends.delete(previous.getFriendshipId()); // 新ID隔离旧通知及过期的处理请求
        }
        var f=new Friendship();f.setRequesterId(sender);f.setReceiverId(receiver);f.setStatus("PENDING");friends.insert(f);
        notifications.createNotification(sender,receiver,"FRIEND_REQUEST",f.getFriendshipId(),"收到新的好友申请");return friends.findById(f.getFriendshipId());
    }
    @Transactional public void handle(Integer actor,Integer id,boolean accept) {
        UserService.require(id!=null && id>0,"申请ID不合法");var snapshot=friends.findById(id);
        if(snapshot==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"申请不存在");
        lockPair(snapshot.getRequesterId(),snapshot.getReceiverId());
        if(!actor.equals(snapshot.getReceiverId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"只有接收者可以处理申请");
        if(friends.transition(id,actor,accept?"ACCEPTED":"REJECTED")!=1) throw new ResponseStatusException(HttpStatus.CONFLICT,"申请已处理或已过期");
        if(accept) notifications.createNotification(actor,snapshot.getRequesterId(),"FRIEND_ACCEPTED",id,"好友申请已被接受");
    }
    @Transactional public void remove(Integer actor,Integer friendId) {
        lockPair(actor,friendId);var f=friends.findPair(actor,friendId);
        if(f==null || !"ACCEPTED".equals(f.getStatus())) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"好友关系不存在");
        friends.delete(f.getFriendshipId());
    }
    public boolean isFriend(Integer userId,Integer friendId) {
        if(userId==null || friendId==null || userId.equals(friendId)) return false;
        var f=friends.findPair(userId,friendId);return f!=null && "ACCEPTED".equals(f.getStatus());
    }
    public PageDTO<FriendRequestDTO> requests(Integer id,int page,int size) {
        size=PageDTO.size(size);
        var items = friends.requests(id, size, PageDTO.offset(page, size)).stream().map(f -> {
            var requester = users.findById(f.getRequesterId());
            return new FriendRequestDTO(f.getFriendshipId(), f.getRequesterId(), f.getReceiverId(),
                    f.getStatus(), f.getCreatedAt(), requester.getUsername(), requester.getNickname());
        }).toList();
        return PageDTO.of(items,friends.countRequests(id),page,size);
    }
    public PageDTO<UserSearchDTO> withRelations(Integer actor,PageDTO<PublicUserDTO> page) {
        var items=page.items().stream().map(u -> {
            String status="NONE";
            if(actor.equals(u.userId())) status="SELF";
            else {
                var f=friends.findPair(actor,u.userId());
                if(f!=null && "ACCEPTED".equals(f.getStatus())) status="FRIEND";
                else if(f!=null && "PENDING".equals(f.getStatus()))
                    status=actor.equals(f.getRequesterId())?"REQUEST_SENT":"REQUEST_RECEIVED";
            }
            return new UserSearchDTO(u.userId(),u.username(),u.nickname(),status);
        }).toList();
        return new PageDTO<>(items,page.total(),page.page(),page.pageSize(),page.totalPages());
    }
    public PageDTO<PublicUserDTO> list(Integer id,int page,int size) { size=PageDTO.size(size);return PageDTO.of(friends.friends(id,size,PageDTO.offset(page,size)),friends.countFriends(id),page,size); }
}
