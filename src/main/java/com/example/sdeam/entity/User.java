package com.example.sdeam.entity;

import java.time.LocalDateTime;

/**
 * 用户。
 */
public class User {

    /** 用户主键。 */
    private Integer userId;

    /** 用户名，唯一。 */
    private String username;
    private String nickname;

    /** 邮箱，唯一。 */
    private String email;

    /** 密码哈希。 */
    private String passwordHash;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    public User() {
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
