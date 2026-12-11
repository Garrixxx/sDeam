package com.example.sdeam.security;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
public final class SecurityUtils {
    private SecurityUtils() {}
    public static Integer getCurrentUserId() {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        if(auth==null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof CustomUserDetails user))
            throw new AuthenticationCredentialsNotFoundException("请先登录");
        return user.getUserId();
    }
}
