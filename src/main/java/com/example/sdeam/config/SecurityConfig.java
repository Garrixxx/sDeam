package com.example.sdeam.config;
import com.example.sdeam.mapper.UserMapper;
import com.example.sdeam.security.*;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.crypto.password.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.cors.*;
import org.springframework.http.HttpMethod;
import java.util.*;
@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() {
        var encoder=new DelegatingPasswordEncoder("bcrypt",Map.of("bcrypt",new BCryptPasswordEncoder(12)));
        // 兼容没有 {bcrypt} 前缀的标准 BCrypt；不接受明文或其他算法。
        encoder.setDefaultPasswordEncoderForMatches(new BCryptPasswordEncoder(12));
        return encoder;
    }
    @Bean CorsConfigurationSource corsConfigurationSource(@Value("${app.security.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}") String origins) {
        var cors=new CorsConfiguration(); cors.setAllowedOrigins(Arrays.asList(origins.split(",")));
        cors.setAllowCredentials(true); cors.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));
        cors.setAllowedHeaders(List.of("Content-Type","X-CSRF-TOKEN"));
        var source=new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/**",cors); return source;
    }
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http,UserMapper users) throws Exception {
        http.cors(c -> {}).csrf(c -> {})
            .requestCache(c -> c.disable())
            .authorizeHttpRequests(a -> a
                .requestMatchers(HttpMethod.GET,"/api/user/csrf","/api/store/home","/api/store/tags","/api/store/search","/api/store/products/*","/api/review/list","/uploads/**").permitAll()
                .requestMatchers(HttpMethod.POST,"/api/user/register","/api/user/login").permitAll()
                .anyRequest().authenticated())
            .formLogin(f -> f.loginProcessingUrl("/api/user/login")
                .successHandler((req,res,auth) -> {res.setContentType("application/json;charset=UTF-8");res.getWriter().write("{\"message\":\"登录成功\"}");})
                .failureHandler((req,res,e) -> SecurityResponse.error(res,401,"BAD_CREDENTIALS","账户或密码错误")))
            .logout(l -> l.logoutUrl("/api/user/logout").deleteCookies("JSESSIONID")
                .logoutSuccessHandler((req,res,auth) -> res.setStatus(204)))
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req,res,ex) -> SecurityResponse.error(res,401,"UNAUTHENTICATED","请先登录"))
                .accessDeniedHandler((req,res,ex) -> SecurityResponse.error(res,403,"FORBIDDEN","无权访问或CSRF令牌无效")))
            .sessionManagement(s -> s.sessionFixation(f -> f.changeSessionId()))
            .addFilterAfter(new SessionCredentialFilter(users),SecurityContextHolderFilter.class);
        return http.build();
    }
}
