package com.example.sdeam.controller;
import com.example.sdeam.dto.*;
import com.example.sdeam.service.UserService;
import com.example.sdeam.service.FriendService;
import com.example.sdeam.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DuplicateKeyException;
import java.util.Map;
@RestController @RequestMapping("/api/user")
public class UserController {
    private final UserService users; private final FriendService friends;
    public UserController(UserService users,FriendService friends) { this.users=users; this.friends=friends; }
    @ExceptionHandler(DuplicateKeyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, Object> duplicateAccount() {
        return Map.of("status", 409, "code", "CONFLICT", "message", "用户名或邮箱已存在");
    }

    @GetMapping("/csrf") public Map<String,String> csrf(CsrfToken token) { return Map.of("token",token.getToken(),"headerName",token.getHeaderName()); }
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED) public UserDTO register(@RequestBody UserRequests.Register req) { return users.register(req); }
    @GetMapping("/me") public UserDTO me() { return users.current(SecurityUtils.getCurrentUserId()); }
    @PutMapping("/profile") public UserDTO profile(@RequestBody UserRequests.Profile req) { return users.profile(SecurityUtils.getCurrentUserId(),req); }
    @PutMapping("/password") @ResponseStatus(HttpStatus.NO_CONTENT) public void password(@RequestBody UserRequests.Password req,HttpServletRequest request) {
        users.changePassword(SecurityUtils.getCurrentUserId(),req);request.getSession().invalidate();SecurityContextHolder.clearContext();
    }
    @GetMapping("/search") public PageDTO<UserSearchDTO> search(@RequestParam String keyword,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int pageSize) { return friends.withRelations(SecurityUtils.getCurrentUserId(),users.search(keyword,page,pageSize)); }
}
