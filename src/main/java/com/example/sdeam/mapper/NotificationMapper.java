package com.example.sdeam.mapper;
import com.example.sdeam.entity.Notification;
import org.apache.ibatis.annotations.*;
import java.util.List;
@Mapper public interface NotificationMapper {
    void insert(Notification notification);
    Notification findEvent(@Param("receiver") Integer receiver,@Param("type") String type,@Param("reference") Integer reference);
    List<Notification> list(@Param("id") Integer id,@Param("size") int size,@Param("offset") long offset);
    long count(Integer id);
    long unread(Integer id);
    int mark(@Param("id") Integer id,@Param("receiver") Integer receiver);
    int markAll(Integer id);
}
