package com.scenic.guide.modules.admin.controller;

import com.scenic.guide.common.Result;
import com.scenic.guide.modules.admin.dto.PasswordChangeRequest;
import com.scenic.guide.modules.admin.dto.ProfileData;
import com.scenic.guide.modules.admin.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 账号资料与修改密码接口（游客 / 管理员共用，按 JWT 角色区分账号表）。
 */
@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/profile")
    public Result<ProfileData> profile() {
        return Result.ok(accountService.profile());
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        accountService.changePassword(request);
        return Result.ok();
    }
}
