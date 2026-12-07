package com.scenic.guide.modules.guide.controller;

import com.scenic.guide.common.Result;
import com.scenic.guide.modules.guide.dto.RealtimeItem;
import com.scenic.guide.modules.guide.service.RealtimeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 实时状态查询（F11）：封闭 / 风险 / 临时管制，只返回生效中的记录。
 */
@RestController
@RequestMapping("/api/realtime")
public class RealtimeController {

    private final RealtimeService realtimeService;

    public RealtimeController(RealtimeService realtimeService) {
        this.realtimeService = realtimeService;
    }

    @GetMapping("/status")
    public Result<List<RealtimeItem>> list(@RequestParam(required = false) String targetType,
            @RequestParam(required = false) String targetCode) {
        return Result.ok(realtimeService.activeList(targetType, targetCode));
    }
}
