package com.example.sdeam.service;
import com.example.sdeam.dto.*;
import com.example.sdeam.entity.User;
import com.example.sdeam.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.nio.charset.StandardCharsets;
@Service
public class UserService {
    private final UserMapper users; private final PasswordEncoder passwords;
    public UserService(UserMapper users,PasswordEncoder passwords) { this.users=users;this.passwords=passwords; }
    public static void require(boolean condition,String message) { if(!condition) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message); }
    private String email(String email) {
        require(email!=null && email.length()<=254 && email.matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+"),"邮箱格式不合法");return email;
    }
    private void password(String password) {
        require(password!=null && password.codePointCount(0,password.length())>=8 && password.getBytes(StandardCharsets.UTF_8).length<=72,"密码至少8字符且最多72字节");
    }
    @Transactional public UserDTO register(UserRequests.Register req) {
        String name=req.username();
        require(name!=null && !name.isBlank() && name.equals(name.trim()) && name.codePointCount(0,name.length())>=2 && name.codePointCount(0,name.length())<=20 && !name.contains("@"),"用户名须2～20字符且不能包含@或首尾空格");
        email(req.email());password(req.password());
        var u=new User();u.setUsername(name);u.setEmail(req.email());u.setPasswordHash(passwords.encode(req.password()));
        users.insert(u);users.insertCart(u.getUserId());return current(u.getUserId());
    }
    public UserDTO current(Integer id) { var user=users.findById(id);if(user==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"用户不存在");return UserDTO.from(user); }
    @Transactional public UserDTO profile(Integer id,UserRequests.Profile req) { email(req.email());users.updateEmail(id,req.email());return current(id); }
    @Transactional public void changePassword(Integer id,UserRequests.Password req) {
        password(req.newPassword());var user=users.lockById(id);
        require(req.oldPassword()!=null && req.oldPassword().getBytes(StandardCharsets.UTF_8).length<=72 && passwords.matches(req.oldPassword(),user.getPasswordHash()),"旧密码错误");
        users.updatePassword(id,passwords.encode(req.newPassword()));
    }
    public PageDTO<PublicUserDTO> search(String keyword,int page,int size) {
        require(keyword!=null && !keyword.isBlank() && keyword.length()<=50,"请提供1～50字符的用户名关键词");size=PageDTO.size(size);
        String pattern="%"+keyword.trim().replace("!","!!").replace("%","!%").replace("_","!_")+"%";
        return PageDTO.of(users.search(pattern,size,PageDTO.offset(page,size)),users.countSearch(pattern),page,size);
    }
}
