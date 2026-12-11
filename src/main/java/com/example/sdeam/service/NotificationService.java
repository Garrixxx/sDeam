package com.example.sdeam.service;
import com.example.sdeam.entity.Notification;
import com.example.sdeam.dto.PageDTO;
import com.example.sdeam.mapper.NotificationMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Set;
@Service public class NotificationService {
    private final NotificationMapper messages;
    public NotificationService(NotificationMapper messages) { this.messages=messages; }
    /** REQUIRED：加入调用方事务；唯一事件键保证重试不重复通知，不使用 REQUIRES_NEW。 */
    @Transactional public Integer createNotification(Integer senderId,Integer receiverId,String type,Integer referenceId,String content) {
        UserService.require(receiverId!=null && receiverId>0 && referenceId!=null && referenceId>0,"接收者和业务ID必填");
        UserService.require(type!=null && Set.of("FRIEND_REQUEST","FRIEND_ACCEPTED","GIFT_RECEIVED").contains(type),"消息类型不合法");
        UserService.require(content!=null && !content.isBlank() && content.length()<=500,"消息内容须1～500字符");
        var n=new Notification();n.setSenderId(senderId);n.setReceiverId(receiverId);n.setType(type);n.setReferenceId(referenceId);n.setContent(content);
        messages.insert(n);return messages.findEvent(receiverId,type,referenceId).getNotificationId();
    }
    public PageDTO<Notification> list(Integer id,int page,int size) { size=PageDTO.size(size);return PageDTO.of(messages.list(id,size,PageDTO.offset(page,size)),messages.count(id),page,size); }
    public long unread(Integer id) { return messages.unread(id); }
    @Transactional public void mark(Integer id,Integer receiver) {
        // MySQL默认返回匹配行数，重复标记同样成功；仅按归属匹配。
        if(messages.mark(id,receiver)==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"消息不存在");
    }
    @Transactional public void markAll(Integer id) { messages.markAll(id); }
}
