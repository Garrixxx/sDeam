package com.example.sdeam.security;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
public final class SecurityResponse {
    private SecurityResponse() {}
    public static void error(HttpServletResponse response,int status,String code,String message) throws IOException {
        response.setStatus(status); response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"status\":"+status+",\"code\":\""+code+"\",\"message\":\""+message+"\"}");
    }
}
