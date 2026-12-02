package com.scenic.guide.modules.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 保存欢迎页三项文案请求。
 */
public class WelcomeDetailRequest {

    @NotBlank(message = "欢迎语不能为空")
    @Size(max = 200, message = "欢迎语最多 200 字")
    private String welcomeMessage;

    @NotBlank(message = "首次使用提示不能为空")
    @Size(max = 200, message = "首次使用提示最多 200 字")
    private String firstTip;

    @NotBlank(message = "免责声明不能为空")
    @Size(max = 300, message = "免责声明最多 300 字")
    private String disclaimer;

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
