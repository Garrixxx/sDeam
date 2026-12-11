package com.example.sdeam.mapper;
import com.example.sdeam.entity.Friendship;
import com.example.sdeam.dto.PublicUserDTO;
import org.apache.ibatis.annotations.*;
import java.util.List;
@Mapper public interface FriendMapper {
    Friendship findPair(@Param("a") Integer a,@Param("b") Integer b);
    Friendship findById(Integer id);
    void insert(Friendship friendship);
    int transition(@Param("id") Integer id,@Param("receiver") Integer receiver,@Param("status") String status);
    void delete(Integer id);
    List<Friendship> requests(@Param("id") Integer id,@Param("size") int size,@Param("offset") long offset);
    long countRequests(Integer id);
    List<PublicUserDTO> friends(@Param("id") Integer id,@Param("size") int size,@Param("offset") long offset);
    long countFriends(Integer id);
}
