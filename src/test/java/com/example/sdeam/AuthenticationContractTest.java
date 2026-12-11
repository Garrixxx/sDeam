package com.example.sdeam;
import com.example.sdeam.entity.User;
import com.example.sdeam.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.*;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.junit.jupiter.api.Assertions.*;
class AuthenticationContractTest {
    @Test void stableIdentityAndExplicitAnonymousFailure() {
        try {
            SecurityContextHolder.clearContext();
            assertThrows(AuthenticationCredentialsNotFoundException.class,SecurityUtils::getCurrentUserId);
            var user=new User();user.setUserId(42);user.setUsername("tester");user.setPasswordHash("internal");
            var principal=new CustomUserDetails(user);
            SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal,null,principal.getAuthorities()));
            assertEquals(Integer.valueOf(42),SecurityUtils.getCurrentUserId());
        } finally { SecurityContextHolder.clearContext(); }
    }
}
