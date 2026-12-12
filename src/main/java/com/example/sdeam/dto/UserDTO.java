package com.example.sdeam.dto;
import com.example.sdeam.entity.User;
import java.time.LocalDateTime;
public record UserDTO(Integer userId, String username, String nickname, String email, LocalDateTime createdAt) {
    public static UserDTO from(User u) { return new UserDTO(u.getUserId(), u.getUsername(), u.getNickname(), u.getEmail(), u.getCreatedAt()); }
}
