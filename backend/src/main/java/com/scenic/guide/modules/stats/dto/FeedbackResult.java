package com.scenic.guide.modules.stats.dto;

/**
 * 评价提交结果 data，对应 api.yaml FeedbackResponse.data。
 */
public class FeedbackResult {

    private Long id;

    public FeedbackResult() {
    }

    public FeedbackResult(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
