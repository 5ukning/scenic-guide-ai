package com.scenic.guide.modules.knowledge.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * FAQ 新增 / 编辑请求体，对应 api.yaml FaqSaveRequest：question / answer / enabled。
 */
public class FaqSaveRequest {

    @NotBlank(message = "问题不能为空")
    private String question;

    @NotBlank(message = "答案不能为空")
    private String answer;

    private Boolean enabled;

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
