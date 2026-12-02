package com.scenic.guide.modules.admin.dto;

import java.time.LocalDateTime;

/**
 * 当前登录账号资料（游客 / 管理员共用）。
 */
public class ProfileData {

    private String username;

    private String role;

    private LocalDateTime createdAt;

    public ProfileData() {
    }

    public ProfileData(String username, String role, LocalDateTime createdAt) {
        this.username = username;
        this.role = role;
        this.createdAt = createdAt;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
