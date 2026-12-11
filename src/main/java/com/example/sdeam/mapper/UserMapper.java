package com.example.sdeam.mapper;
import com.example.sdeam.entity.User;
import com.example.sdeam.dto.PublicUserDTO;
import org.apache.ibatis.annotations.*;
import java.util.List;
@Mapper public interface UserMapper {
    User findById(Integer id);
    User lockById(Integer id);
    User findByLogin(String login);
    void insert(User user);
    void insertCart(Integer id);
    void updateEmail(@Param("id") Integer id,@Param("email") String email);
    void updatePassword(@Param("id") Integer id,@Param("hash") String hash);
    List<PublicUserDTO> search(@Param("pattern") String pattern,@Param("size") int size,@Param("offset") long offset);
    long countSearch(String pattern);
}
