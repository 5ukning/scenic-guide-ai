package com.scenic.guide.modules.guide.controller;

import com.scenic.guide.common.Result;
import com.scenic.guide.modules.guide.dto.CheckinRequest;
import com.scenic.guide.modules.guide.dto.GuidanceData;
import com.scenic.guide.modules.guide.dto.ProgressData;
import com.scenic.guide.modules.guide.dto.ProgressUpdateRequest;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.service.CurrentVisitor;
import com.scenic.guide.modules.guide.service.ProgressService;
import com.scenic.guide.modules.guide.service.TripService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 行进进度接口，对应 api.yaml 的 getGuidance / checkinProgress / updateProgress。
 */
@RestController
@RequestMapping("/api/trip/{tripId}")
public class ProgressController {

    private final ProgressService progressService;

    private final TripService tripService;

    private final CurrentVisitor currentVisitor;

    public ProgressController(ProgressService progressService, TripService tripService,
            CurrentVisitor currentVisitor) {
        this.progressService = progressService;
        this.tripService = tripService;
        this.currentVisitor = currentVisitor;
    }

    @GetMapping("/guidance")
    public Result<GuidanceData> guidance(@PathVariable Long tripId,
            @RequestParam(required = false) Long planId) {
        Trip trip = requireTrip(tripId);
        return Result.ok(progressService.guidance(trip, planId));
    }

    @PostMapping("/progress/checkin")
    public Result<ProgressData> checkin(@PathVariable Long tripId,
            @Valid @RequestBody CheckinRequest request) {
        Trip trip = requireTrip(tripId);
        return Result.ok(progressService.checkin(trip, request));
    }

    @PutMapping("/progress")
    public Result<ProgressData> update(@PathVariable Long tripId,
            @Valid @RequestBody ProgressUpdateRequest request) {
        Trip trip = requireTrip(tripId);
        return Result.ok(progressService.update(trip, request));
    }

    private Trip requireTrip(Long tripId) {
        return tripService.requireOwned(tripId, currentVisitor.requireVisitorId());
    }
}
