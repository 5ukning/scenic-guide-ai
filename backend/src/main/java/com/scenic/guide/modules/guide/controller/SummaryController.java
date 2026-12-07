package com.scenic.guide.modules.guide.controller;

import com.scenic.guide.common.Result;
import com.scenic.guide.modules.guide.dto.FinishRequest;
import com.scenic.guide.modules.guide.dto.ShareData;
import com.scenic.guide.modules.guide.dto.SummaryData;
import com.scenic.guide.modules.guide.dto.TripDetail;
import com.scenic.guide.modules.guide.dto.WishlistItem;
import com.scenic.guide.modules.guide.dto.WishlistRequest;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.service.CurrentVisitor;
import com.scenic.guide.modules.guide.service.SummaryService;
import com.scenic.guide.modules.guide.service.TripService;
import com.scenic.guide.modules.guide.service.WishlistService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 结算与分享接口，对应 api.yaml 的 finishTrip / getTripSummary / getTripShare。
 */
@RestController
@RequestMapping("/api/trip/{tripId}")
public class SummaryController {

    private final SummaryService summaryService;

    private final TripService tripService;

    private final WishlistService wishlistService;

    private final CurrentVisitor currentVisitor;

    public SummaryController(SummaryService summaryService, TripService tripService,
            WishlistService wishlistService, CurrentVisitor currentVisitor) {
        this.summaryService = summaryService;
        this.tripService = tripService;
        this.wishlistService = wishlistService;
        this.currentVisitor = currentVisitor;
    }

    @PostMapping("/finish")
    public Result<TripDetail> finish(@PathVariable Long tripId, @Valid @RequestBody FinishRequest request) {
        Trip trip = requireTrip(tripId);
        return Result.ok(summaryService.finish(trip, request));
    }

    @GetMapping("/summary")
    public Result<SummaryData> summary(@PathVariable Long tripId) {
        Trip trip = requireTrip(tripId);
        return Result.ok(summaryService.summary(trip));
    }

    @GetMapping("/share")
    public Result<ShareData> share(@PathVariable Long tripId) {
        Trip trip = requireTrip(tripId);
        return Result.ok(summaryService.share(trip));
    }

    @PostMapping("/wishlist")
    public Result<WishlistItem> addWishlist(@PathVariable Long tripId,
            @Valid @RequestBody WishlistRequest request) {
        Trip trip = requireTrip(tripId);
        Long visitorId = currentVisitor.requireVisitorId();
        return Result.ok(wishlistService.add(visitorId, trip.getId(), request.getPoiId()));
    }

    private Trip requireTrip(Long tripId) {
        return tripService.requireOwned(tripId, currentVisitor.requireVisitorId());
    }
}
