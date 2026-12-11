package com.example.sdeam.controller;
import com.example.sdeam.dto.PageDTO;
import com.example.sdeam.entity.Notification;
import com.example.sdeam.service.NotificationService;
import com.example.sdeam.security.SecurityUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.Map;
@RestController @RequestMapping("/api/notification")
public class NotificationController {
    private final NotificationService notifications;
    public NotificationController(NotificationService notifications) { this.notifications=notifications; }
    @GetMapping("/list") public PageDTO<Notification> list(@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int pageSize) { return notifications.list(SecurityUtils.getCurrentUserId(),page,pageSize); }
    @GetMapping("/unread-count") public Map<String,Long> unread() { return Map.of("unreadCount",notifications.unread(SecurityUtils.getCurrentUserId())); }
    @PutMapping("/{id}/read") @ResponseStatus(HttpStatus.NO_CONTENT) public void mark(@PathVariable Integer id) { notifications.mark(id,SecurityUtils.getCurrentUserId()); }
    @PutMapping("/read-all") @ResponseStatus(HttpStatus.NO_CONTENT) public void all() { notifications.markAll(SecurityUtils.getCurrentUserId()); }
}
