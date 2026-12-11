package com.example.sdeam.dto;
public final class UserRequests {
    private UserRequests() {}
    public record Register(String username, String email, String password) {}
    public record Profile(String email) {}
    public record Password(String oldPassword, String newPassword) {}
    public record Friend(Integer receiverId) {}
    public record Request(Integer friendshipId) {}
}
