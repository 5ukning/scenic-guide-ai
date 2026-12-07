package com.scenic.guide.modules.guide.controller;

import com.scenic.guide.common.PageResult;
import com.scenic.guide.common.Result;
import com.scenic.guide.modules.guide.dto.PlanChangePreview;
import com.scenic.guide.modules.guide.dto.PlanChangeRequest;
import com.scenic.guide.modules.guide.dto.PlanChangeResult;
import com.scenic.guide.modules.guide.dto.PlanCreateRequest;
import com.scenic.guide.modules.guide.dto.PlanDetail;
import com.scenic.guide.modules.guide.dto.PlanDiff;
import com.scenic.guide.modules.guide.dto.PlanOption;
import com.scenic.guide.modules.guide.dto.PlanSplitRequest;
import com.scenic.guide.modules.guide.dto.TripCreateRequest;
import com.scenic.guide.modules.guide.dto.TripDetail;
import com.scenic.guide.modules.guide.dto.TripItem;
import com.scenic.guide.modules.guide.dto.TripSplitResult;
import com.scenic.guide.modules.guide.dto.WishlistItem;
import com.scenic.guide.modules.guide.dto.WishlistRequest;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.service.CurrentVisitor;
import com.scenic.guide.modules.guide.service.PlanService;
import com.scenic.guide.modules.guide.service.SplitService;
import com.scenic.guide.modules.guide.service.WishlistService;
import com.scenic.guide.modules.guide.service.TripService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    private final SplitService splitService;

    private final WishlistService wishlistService;

    private final CurrentVisitor currentVisitor;

    public TripController(TripService tripService, PlanService planService, SplitService splitService,
            WishlistService wishlistService, CurrentVisitor currentVisitor) {
        this.tripService = tripService;
        this.planService = planService;
        this.splitService = splitService;
        this.wishlistService = wishlistService;
        this.currentVisitor = currentVisitor;
    }

    @PostMapping
    public Result<TripDetail> create(@Valid @RequestBody TripCreateRequest request) {
        Long visitorId = currentVisitor.requireVisitorId();
        return Result.ok(tripService.create(visitorId, request.getEntryId()));
    }

    /** 我的行程（F12）：本人行程分页 + 版本链摘要。 */
    @GetMapping("/history")
    public Result<PageResult<TripItem>> history(@RequestParam(required = false) String state,
            @RequestParam(defaultValue = "1") int current, @RequestParam(defaultValue = "10") int size) {
        return Result.ok(tripService.history(currentVisitor.requireVisitorId(), state, current, size));
    }

    /** 下次清单（跨行程，按游客维度）。 */
    @GetMapping("/wishlist")
    public Result<List<WishlistItem>> wishlist() {
        return Result.ok(wishlistService.list(currentVisitor.requireVisitorId()));
    }

    /** 从下次清单删除；幂等。 */
    @DeleteMapping("/wishlist/{poiId}")
    public Result<Void> removeWishlist(@PathVariable Long poiId) {
        wishlistService.remove(currentVisitor.requireVisitorId(), poiId);
        return Result.ok(null);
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

    @PostMapping("/{tripId}/plans/{planId}/change")
    public Result<PlanChangeResult> changePlan(@PathVariable Long tripId, @PathVariable Long planId,
            @Valid @RequestBody PlanChangeRequest request) {
        Trip trip = requireTrip(tripId);
        return Result.ok(planService.change(trip, planId, request));
    }

    @GetMapping("/{tripId}/plans/{planId}/diff")
    public Result<PlanDiff> planDiff(@PathVariable Long tripId, @PathVariable Long planId,
            @RequestParam(required = false) Long againstId) {
        Trip trip = requireTrip(tripId);
        return Result.ok(planService.diff(trip, planId, againstId));
    }

    /**
     * 变更预览（V-15）：只算不落库，供确认页先看差异与双轨路线。
     *
     * <p>用 GET + query 而不是 POST，避免被当成写操作重试。</p>
     */
    @GetMapping("/{tripId}/plans/{planId}/change-preview")
    public Result<PlanChangePreview> previewChange(@PathVariable Long tripId, @PathVariable Long planId,
            @RequestParam(required = false) Long targetId, @RequestParam(required = false) Long exitId,
            @RequestParam(required = false) Long branchPoiId, @RequestParam(required = false) String reason) {
        Trip trip = requireTrip(tripId);
        PlanChangeRequest request = new PlanChangeRequest();
        request.setTargetId(targetId);
        request.setExitId(exitId);
        request.setBranchPoiId(branchPoiId);
        request.setReason(reason);
        return Result.ok(planService.previewChange(trip, planId, request));
    }

    /** 分队（F6）：两条计划 + 两条独立进度，不计入 change_count。 */
    @PostMapping("/{tripId}/split")
    public Result<TripSplitResult> split(@PathVariable Long tripId, @Valid @RequestBody PlanSplitRequest request) {
        Trip trip = requireTrip(tripId);
        return Result.ok(splitService.split(trip, request));
    }

    @PostMapping("/{tripId}/plans/{planId}/restore")
    public Result<PlanDetail> restorePlan(@PathVariable Long tripId, @PathVariable Long planId) {
        Trip trip = requireTrip(tripId);
        return Result.ok(planService.restore(trip, planId));
    }

    private Trip requireTrip(Long tripId) {
        return tripService.requireOwned(tripId, currentVisitor.requireVisitorId());
    }
}
