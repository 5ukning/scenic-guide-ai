package com.scenic.guide.modules.admin.controller;

import com.scenic.guide.common.Result;
import com.scenic.guide.modules.admin.dto.DocumentPermissionListData;
import com.scenic.guide.modules.admin.dto.DocumentPermissionUpdateRequest;
import com.scenic.guide.modules.admin.dto.SystemConfigItem;
import com.scenic.guide.modules.admin.dto.WelcomeConfigRequest;
import com.scenic.guide.modules.admin.dto.WelcomeDetailData;
import com.scenic.guide.modules.admin.dto.WelcomeDetailRequest;
import com.scenic.guide.modules.admin.service.ConfigService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台配置接口入口，对应 api.yaml 的 listDocumentPermissions / updateDocumentPermissions /
 * getWelcomeConfig / updateWelcomeConfig。
 */
@RestController
@RequestMapping("/api/admin")
public class ConfigController {

    private final ConfigService configService;

    public ConfigController(ConfigService configService) {
        this.configService = configService;
    }

    @GetMapping("/permissions")
    public Result<DocumentPermissionListData> listPermissions() {
        return Result.ok(new DocumentPermissionListData(configService.listPermissions()));
    }

    @PutMapping("/permissions")
    public Result<DocumentPermissionListData> updatePermissions(
            @Valid @RequestBody DocumentPermissionUpdateRequest request) {
        return Result.ok(new DocumentPermissionListData(configService.updatePermissions(request)));
    }

    @GetMapping("/config/welcome")
    public Result<SystemConfigItem> getWelcomeConfig() {
        return Result.ok(configService.getWelcomeConfig());
    }

    @PutMapping("/config/welcome")
    public Result<SystemConfigItem> updateWelcomeConfig(@Valid @RequestBody WelcomeConfigRequest request) {
        return Result.ok(configService.updateWelcomeConfig(request.getConfigValue()));
    }

    @GetMapping("/config/welcome-detail")
    public Result<WelcomeDetailData> getWelcomeDetail() {
        return Result.ok(configService.getWelcomeDetail());
    }

    @PutMapping("/config/welcome-detail")
    public Result<WelcomeDetailData> updateWelcomeDetail(@Valid @RequestBody WelcomeDetailRequest request) {
        return Result.ok(configService.updateWelcomeDetail(request));
    }
}
