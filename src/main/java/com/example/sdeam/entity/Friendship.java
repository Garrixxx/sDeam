package com.example.sdeam.entity;

import java.time.LocalDateTime;

public class Friendship {
    private Integer friendshipId;
    private Integer requesterId;
    private Integer receiverId;
    private String status;
    private LocalDateTime createdAt;
    public Friendship() {}
    public Integer getFriendshipId() { return friendshipId; }
    public void setFriendshipId(Integer friendshipId) { this.friendshipId = friendshipId; }
    public Integer getRequesterId() { return requesterId; }
    public void setRequesterId(Integer requesterId) { this.requesterId = requesterId; }
    public Integer getReceiverId() { return receiverId; }
    public void setReceiverId(Integer receiverId) { this.receiverId = receiverId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
