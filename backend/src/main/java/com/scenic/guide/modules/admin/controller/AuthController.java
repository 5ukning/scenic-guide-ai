package com.scenic.guide.modules.admin.controller;

import com.scenic.guide.common.Result;
import com.scenic.guide.modules.admin.dto.LoginData;
import com.scenic.guide.modules.admin.dto.LoginRequest;
import com.scenic.guide.modules.admin.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录 / 退出接口入口，对应 api.yaml 的 visitorLogin / adminLogin / adminLogout。
 */
@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/api/visitor/login")
    public Result<LoginData> visitorLogin(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.visitorLogin(request));
    }

    @PostMapping("/api/admin/login")
    public Result<LoginData> adminLogin(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.adminLogin(request));
    }

    @PostMapping("/api/admin/logout")
    public Result<Void> adminLogout() {
        authService.logout();
        return Result.ok();
    }
}
