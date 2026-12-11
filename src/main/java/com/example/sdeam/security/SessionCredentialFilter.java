package com.example.sdeam.security;
import com.example.sdeam.mapper.UserMapper;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.core.context.SecurityContextHolder;
import java.io.IOException;
/** 对比数据库凭据，使改密前签发的全部 Session 在下一次请求失效，也覆盖并发登录。 */
public class SessionCredentialFilter extends OncePerRequestFilter {
    private final UserMapper users;
    public SessionCredentialFilter(UserMapper users) { this.users=users; }
    protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        if(auth!=null && auth.getPrincipal() instanceof CustomUserDetails principal) {
            var current=users.findById(principal.getUserId());
            if(current==null || !current.getPasswordHash().equals(principal.getPassword())) {
                if(req.getSession(false)!=null) req.getSession(false).invalidate();
                SecurityContextHolder.clearContext();
                SecurityResponse.error(res,401,"SESSION_EXPIRED","登录已失效，请重新登录"); return;
            }
        }
        chain.doFilter(req,res);
    }
}
