package com.scenic.guide.modules.stats.controller;

import com.scenic.guide.common.Result;
import com.scenic.guide.modules.stats.dto.FeedbackRequest;
import com.scenic.guide.modules.stats.dto.FeedbackResult;
import com.scenic.guide.modules.stats.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 评价接口入口，对应 api.yaml 的 submitFeedback。
 */
@RestController
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping("/api/feedback")
    public Result<FeedbackResult> submit(@Valid @RequestBody FeedbackRequest request) {
        return Result.ok(feedbackService.submit(request));
    }
}
