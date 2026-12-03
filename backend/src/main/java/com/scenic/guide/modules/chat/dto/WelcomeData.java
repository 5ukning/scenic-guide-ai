package com.scenic.guide.modules.chat.dto;

/**
 * 欢迎语响应 data，对应 api.yaml WelcomeResponse.data。
 */
public class WelcomeData {

    private String configValue;

    public WelcomeData() {
    }

    public WelcomeData(String configValue) {
        this.configValue = configValue;
    }

    public String getConfigValue() {
        return configValue;
    }

    public void setConfigValue(String configValue) {
        this.configValue = configValue;
    }
}
