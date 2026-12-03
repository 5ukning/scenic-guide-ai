package com.scenic.guide.modules.stats.controller;

import com.scenic.guide.common.PageResult;
import com.scenic.guide.common.Result;
import com.scenic.guide.modules.chat.dto.MessageListData;
import com.scenic.guide.modules.stats.dto.ConversationItem;
import com.scenic.guide.modules.stats.dto.PopularQuestion;
import com.scenic.guide.modules.stats.dto.SatisfactionData;
import com.scenic.guide.modules.stats.dto.StatsOverviewData;
import com.scenic.guide.modules.stats.service.StatsService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * 统计接口入口，对应 api.yaml 的 getStatsOverview / listConversations /
 * listConversationMessages / getHotQuestions / getSatisfaction。
 */
@RestController
@RequestMapping("/api/stats")
@Validated
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/overview")
    public Result<StatsOverviewData> overview(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return Result.ok(statsService.overview(from, to));
    }

    @GetMapping("/conversations")
    public Result<PageResult<ConversationItem>> conversations(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码从 1 开始") int current,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页条数至少为 1") @Max(value = 100, message = "每页条数最多 100") int size) {
        return Result.ok(statsService.conversations(from, to, current, size));
    }

    @GetMapping("/conversations/{id}/messages")
    public Result<MessageListData> conversationMessages(@PathVariable Long id) {
        return Result.ok(statsService.conversationMessages(id));
    }

    @GetMapping("/hot-questions")
    public Result<PageResult<PopularQuestion>> hotQuestions(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "条数至少 1") @Max(value = 100, message = "条数最多 100") int limit) {
        return Result.ok(statsService.hotQuestions(from, to, limit));
    }

    @GetMapping("/satisfaction")
    public Result<SatisfactionData> satisfaction(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return Result.ok(statsService.satisfaction(from, to));
    }
}
