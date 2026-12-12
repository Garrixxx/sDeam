package com.example.sdeam.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.util.Map;
@RestControllerAdvice(assignableTypes={UserController.class,FriendController.class,NotificationController.class,TradeController.class})
public class UserExceptionHandler {
    private ResponseEntity<?> error(int status,String code,String message) { return ResponseEntity.status(status).body(Map.of("status",status,"code",code,"message",message)); }
    @ExceptionHandler(ResponseStatusException.class) ResponseEntity<?> business(ResponseStatusException e) { return error(e.getStatusCode().value(),"BUSINESS_ERROR",e.getReason()==null?"请求失败":e.getReason()); }
    @ExceptionHandler(DuplicateKeyException.class) ResponseEntity<?> duplicate() { return error(409,"CONFLICT","用户名、邮箱或业务记录已存在"); }
    @ExceptionHandler(AuthenticationException.class) ResponseEntity<?> auth() { return error(401,"UNAUTHENTICATED","请先登录"); }
    @ExceptionHandler({HttpMessageNotReadableException.class,MethodArgumentTypeMismatchException.class}) ResponseEntity<?> invalid() { return error(400,"INVALID_REQUEST","请求参数格式错误"); }
}
