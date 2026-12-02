package com.scenic.guide.modules.admin.dto;

/**
 * 欢迎页三项文案（可编辑），供后台「欢迎语配置」读写。
 */
public class WelcomeDetailData {

    private String welcomeMessage;

    private String firstTip;

    private String disclaimer;

    public WelcomeDetailData() {
    }

    public WelcomeDetailData(String welcomeMessage, String firstTip, String disclaimer) {
        this.welcomeMessage = welcomeMessage;
        this.firstTip = firstTip;
        this.disclaimer = disclaimer;
    }

    public String getWelcomeMessage() {
        return welcomeMessage;
    }

    public void setWelcomeMessage(String welcomeMessage) {
        this.welcomeMessage = welcomeMessage;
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
