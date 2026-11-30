package com.scenic.guide.modules.admin.dto;

/**
 * 登录响应 data，对应 api.yaml LoginResponse.data：token / expiresIn / role。
 */
public class LoginData {

    private String token;

    private Integer expiresIn;

    private String role;

    public LoginData() {
    }

    public LoginData(String token, Integer expiresIn, String role) {
        this.token = token;
        this.expiresIn = expiresIn;
        this.role = role;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public Integer getExpiresIn() {
        return expiresIn;
    }

    public void setExpiresIn(Integer expiresIn) {
        this.expiresIn = expiresIn;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
