package com.example.sdeam.security;
import com.example.sdeam.mapper.UserMapper;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
@Service
public class CustomUserDetailsService implements UserDetailsService {
    private final UserMapper users;
    public CustomUserDetailsService(UserMapper users) { this.users=users; }
    public UserDetails loadUserByUsername(String login) {
        var user=users.findByLogin(login == null ? "" : login.trim());
        if(user==null) throw new UsernameNotFoundException("账户或密码错误");
        return new CustomUserDetails(user);
    }
}
