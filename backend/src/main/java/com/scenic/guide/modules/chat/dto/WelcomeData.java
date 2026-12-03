package com.scenic.guide.modules.chat.dto;

/**
 * 欢迎页文案响应 data，对应 api.yaml WelcomeResponse.data。
 *
 * <p>configValue 为问答入口欢迎语；firstTip / disclaimer 供欢迎页展示，
 * 三者在后台「欢迎语配置」统一维护。</p>
 */
public class WelcomeData {

    private String configValue;

    private String firstTip;

    private String disclaimer;

    public WelcomeData() {
    }

    public WelcomeData(String configValue, String firstTip, String disclaimer) {
        this.configValue = configValue;
        this.firstTip = firstTip;
        this.disclaimer = disclaimer;
    }

    public String getConfigValue() {
        return configValue;
    }

    public void setConfigValue(String configValue) {
        this.configValue = configValue;
    }

    public String getFirstTip() {
        return firstTip;
    }

    public void setFirstTip(String firstTip) {
        this.firstTip = firstTip;
    }

    public String getDisclaimer() {
        return disclaimer;
    }

    public void setDisclaimer(String disclaimer) {
        this.disclaimer = disclaimer;
    }
}
