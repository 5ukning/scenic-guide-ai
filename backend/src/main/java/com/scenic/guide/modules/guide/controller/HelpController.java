package com.scenic.guide.modules.guide.controller;

import com.scenic.guide.common.Result;
import com.scenic.guide.modules.guide.dto.HelpData;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.service.CurrentVisitor;
import com.scenic.guide.modules.guide.service.HelpService;
import com.scenic.guide.modules.guide.service.TripService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 求助入口（F12）：一点就出电话与最近下撤点，不依赖对话、不推断位置。
 */
@RestController
public class HelpController {

    private final HelpService helpService;

    private final TripService tripService;

    private final CurrentVisitor currentVisitor;

    public HelpController(HelpService helpService, TripService tripService, CurrentVisitor currentVisitor) {
        this.helpService = helpService;
        this.tripService = tripService;
        this.currentVisitor = currentVisitor;
    }

    /**
     * 求助信息。不传 tripId 时只返回电话（用户在登录前也能拿到号码）。
     */
    @GetMapping("/api/help")
    public Result<HelpData> help(@RequestParam(required = false) Long tripId,
            @RequestParam(required = false) Long planId) {
        Trip trip = null;
        if (tripId != null) {
            trip = tripService.requireOwned(tripId, currentVisitor.requireVisitorId());
        }
        return Result.ok(helpService.help(trip, planId));
    }
}
