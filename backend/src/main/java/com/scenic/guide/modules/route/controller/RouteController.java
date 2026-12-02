package com.scenic.guide.modules.route.controller;

import com.scenic.guide.common.PageResult;
import com.scenic.guide.common.Result;
import com.scenic.guide.modules.route.dto.RouteDetail;
import com.scenic.guide.modules.route.dto.RouteItem;
import com.scenic.guide.modules.route.dto.RouteSaveRequest;
import com.scenic.guide.modules.route.dto.RouteTagsData;
import com.scenic.guide.modules.route.service.RouteService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 路线接口入口，对应 api.yaml 的 recommendRoutes / createRoute / listRouteTags /
 * getRoute / updateRoute / deleteRoute。
 */
@RestController
@RequestMapping("/api/route")
@Validated
public class RouteController {

    private final RouteService routeService;

    public RouteController(RouteService routeService) {
        this.routeService = routeService;
    }

    @GetMapping("/recommendations")
    public Result<PageResult<RouteItem>> recommend(
            @RequestParam(required = false) String tags,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码从 1 开始") int current,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页条数至少为 1") @Max(value = 100, message = "每页条数最多 100") int size) {
        return Result.ok(routeService.recommend(tags, current, size));
    }

    @PostMapping
    public Result<RouteDetail> create(@Valid @RequestBody RouteSaveRequest request) {
        return Result.ok(routeService.create(request));
    }

    @GetMapping("/tags")
    public Result<RouteTagsData> tags() {
        return Result.ok(routeService.tags());
    }

    @GetMapping("/{id}")
    public Result<RouteDetail> get(@PathVariable Long id) {
        return Result.ok(routeService.get(id));
    }

    @PutMapping("/{id}")
    public Result<RouteDetail> update(@PathVariable Long id, @Valid @RequestBody RouteSaveRequest request) {
        return Result.ok(routeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        routeService.delete(id);
        return Result.ok();
    }
}
