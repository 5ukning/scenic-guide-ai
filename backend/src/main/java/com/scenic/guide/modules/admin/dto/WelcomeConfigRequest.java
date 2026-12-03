package com.scenic.guide.modules.admin.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 保存欢迎语配置请求，对应 api.yaml WelcomeConfigRequest。
 */
public class WelcomeConfigRequest {

    @NotBlank(message = "欢迎语内容不能为空")
    private String configValue;

    public String getConfigValue() {
        return configValue;
    }

    public void setConfigValue(String configValue) {
        this.configValue = configValue;
    }
}
