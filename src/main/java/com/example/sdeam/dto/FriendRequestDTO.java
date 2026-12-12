package com.example.sdeam.dto;
import java.time.LocalDateTime;
public record FriendRequestDTO(Integer friendshipId, Integer requesterId, Integer receiverId,
        String status, LocalDateTime createdAt, String requesterUsername, String requesterNickname) {}
