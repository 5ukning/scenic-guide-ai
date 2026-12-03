package com.scenic.guide.modules.admin.dto;

import java.time.LocalDateTime;

/**
 * 系统配置项，对应 api.yaml SystemConfigItem。
 */
public class SystemConfigItem {

    private String configKey;

    private String configValue;

    private LocalDateTime updatedAt;

    public SystemConfigItem() {
    }

    public SystemConfigItem(String configKey, String configValue, LocalDateTime updatedAt) {
        this.configKey = configKey;
        this.configValue = configValue;
        this.updatedAt = updatedAt;
    }

    public String getConfigKey() {
        return configKey;
    }

    public void setConfigKey(String configKey) {
        this.configKey = configKey;
    }

    public String getConfigValue() {
        return configValue;
    }

    public void setConfigValue(String configValue) {
        this.configValue = configValue;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
