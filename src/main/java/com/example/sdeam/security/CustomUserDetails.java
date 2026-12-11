package com.example.sdeam.security;
import com.example.sdeam.entity.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.util.Collection;
import java.util.List;
public final class CustomUserDetails implements UserDetails {
    private static final long serialVersionUID = 1L;
    private final Integer userId;
    private final String username;
    private final String passwordHash;
    public CustomUserDetails(User u) { userId=u.getUserId(); username=u.getUsername(); passwordHash=u.getPasswordHash(); }
    public Integer getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getPassword() { return passwordHash; }
    public Collection<? extends GrantedAuthority> getAuthorities() { return List.of(new SimpleGrantedAuthority("ROLE_USER")); }
}
