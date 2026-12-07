package com.scenic.guide.modules.guide.controller;

import com.scenic.guide.common.Result;
import com.scenic.guide.modules.guide.dto.PlanCreateRequest;
import com.scenic.guide.modules.guide.dto.PlanDetail;
import com.scenic.guide.modules.guide.dto.PlanOption;
import com.scenic.guide.modules.guide.dto.TripCreateRequest;
import com.scenic.guide.modules.guide.dto.TripDetail;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.service.CurrentVisitor;
import com.scenic.guide.modules.guide.service.PlanService;
import com.scenic.guide.modules.guide.service.TripService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 行程与计划接口，对应 api.yaml 的 createTrip / getTripDetail / listPlanOptions /
 * createPlan / getPlanDetail。
 */
@RestController
@RequestMapping("/api/trip")
public class TripController {

    private final TripService tripService;

    private final PlanService planService;

    private final CurrentVisitor currentVisitor;

    public TripController(TripService tripService, PlanService planService, CurrentVisitor currentVisitor) {
        this.tripService = tripService;
        this.planService = planService;
        this.currentVisitor = currentVisitor;
    }

    @PostMapping
    public Result<TripDetail> create(@Valid @RequestBody TripCreateRequest request) {
        Long visitorId = currentVisitor.requireVisitorId();
        return Result.ok(tripService.create(visitorId, request.getEntryId()));
    }

    @GetMapping("/{tripId}")
    public Result<TripDetail> detail(@PathVariable Long tripId) {
        Long visitorId = currentVisitor.requireVisitorId();
        return Result.ok(tripService.detail(tripId, visitorId));
    }

    @GetMapping("/{tripId}/plan-options")
    public Result<List<PlanOption>> planOptions(@PathVariable Long tripId) {
        Trip trip = requireTrip(tripId);
        return Result.ok(planService.options(trip));
    }

    @PostMapping("/{tripId}/plans")
    public Result<PlanDetail> createPlan(@PathVariable Long tripId, @Valid @RequestBody PlanCreateRequest request) {
        Trip trip = requireTrip(tripId);
        return Result.ok(planService.create(trip, request));
    }

    @GetMapping("/{tripId}/plans/{planId}")
    public Result<PlanDetail> planDetail(@PathVariable Long tripId, @PathVariable Long planId) {
        Trip trip = requireTrip(tripId);
        return Result.ok(planService.detail(planId, trip));
    }

    private Trip requireTrip(Long tripId) {
        return tripService.requireOwned(tripId, currentVisitor.requireVisitorId());
    }
}
