package com.scenic.guide.modules.guide.controller;

import com.scenic.guide.common.Result;
import com.scenic.guide.modules.guide.dto.DecisionCard;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.service.CurrentVisitor;
import com.scenic.guide.modules.guide.service.DecisionService;
import com.scenic.guide.modules.guide.service.TripService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 决策卡查询，对应 api.yaml 的 getDecisionCard。当前节点不在枢纽白名单时 data 为 null。
 */
@RestController
@RequestMapping("/api/trip/{tripId}")
public class DecisionController {

    private final DecisionService decisionService;

    private final TripService tripService;

    private final CurrentVisitor currentVisitor;

    public DecisionController(DecisionService decisionService, TripService tripService,
            CurrentVisitor currentVisitor) {
        this.decisionService = decisionService;
        this.tripService = tripService;
        this.currentVisitor = currentVisitor;
    }

    @GetMapping("/decision")
    public Result<DecisionCard> card(@PathVariable Long tripId,
            @RequestParam(required = false) Long planId,
            @RequestParam(required = false) Long poiId) {
        Trip trip = tripService.requireOwned(tripId, currentVisitor.requireVisitorId());
        return Result.ok(decisionService.peek(trip, planId, poiId));
    }
}
