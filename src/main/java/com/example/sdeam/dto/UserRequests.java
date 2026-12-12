package com.example.sdeam.dto;
public final class UserRequests {
    private UserRequests() {}
    public record Register(String username, String email, String password, String nickname) {
        public Register(String username, String email, String password) { this(username, email, password, null); }
    }
    public record Profile(String email, String nickname) {}
    public record Password(String oldPassword, String newPassword) {}
    public record Friend(Integer receiverId) {}
    public record Request(Integer friendshipId) {}
}
