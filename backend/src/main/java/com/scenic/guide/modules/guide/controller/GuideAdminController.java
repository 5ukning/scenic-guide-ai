package com.scenic.guide.modules.guide.controller;

import com.scenic.guide.common.PageResult;
import com.scenic.guide.common.Result;
import com.scenic.guide.modules.guide.dto.EdgeItem;
import com.scenic.guide.modules.guide.dto.EdgeSaveRequest;
import com.scenic.guide.modules.guide.dto.PoiItem;
import com.scenic.guide.modules.guide.dto.PoiSaveRequest;
import com.scenic.guide.modules.guide.dto.RealtimeItem;
import com.scenic.guide.modules.guide.dto.RealtimeSaveRequest;
import com.scenic.guide.modules.guide.service.GuideAdminService;
import jakarta.validation.Valid;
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
 * 管理端导览配置接口，对应 api.yaml 的 poi / edge / realtime 三组管理端 path。
 *
 * <p>路径挂在 {@code /api/admin/**} 下，鉴权直接复用 SecurityConfig 的
 * ADMIN / OPERATOR 规则，不在控制器里重复判断角色。</p>
 */
@RestController
@RequestMapping("/api/admin")
public class GuideAdminController {

    private final GuideAdminService guideAdminService;

    public GuideAdminController(GuideAdminService guideAdminService) {
        this.guideAdminService = guideAdminService;
    }

    @GetMapping("/poi")
    public Result<PageResult<PoiItem>> listPoi(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(guideAdminService.pagePoi(keyword, type, status, current, size));
    }

    @PostMapping("/poi")
    public Result<PoiItem> createPoi(@Valid @RequestBody PoiSaveRequest request) {
        return Result.ok(guideAdminService.savePoi(null, request));
    }

    @PutMapping("/poi/{id}")
    public Result<PoiItem> updatePoi(@PathVariable Long id, @Valid @RequestBody PoiSaveRequest request) {
        return Result.ok(guideAdminService.savePoi(id, request));
    }

    @DeleteMapping("/poi/{id}")
    public Result<Void> deletePoi(@PathVariable Long id) {
        guideAdminService.deletePoi(id);
        return Result.ok(null);
    }

    @GetMapping("/edge")
    public Result<PageResult<EdgeItem>> listEdge(
            @RequestParam(required = false) Long fromPoiId,
            @RequestParam(required = false) Long toPoiId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(guideAdminService.pageEdge(fromPoiId, toPoiId, keyword, current, size));
    }

    @PostMapping("/edge")
    public Result<EdgeItem> createEdge(@Valid @RequestBody EdgeSaveRequest request) {
        return Result.ok(guideAdminService.saveEdge(null, request));
    }

    @PutMapping("/edge/{id}")
    public Result<EdgeItem> updateEdge(@PathVariable Long id, @Valid @RequestBody EdgeSaveRequest request) {
        return Result.ok(guideAdminService.saveEdge(id, request));
    }

    @DeleteMapping("/edge/{id}")
    public Result<Void> deleteEdge(@PathVariable Long id) {
        guideAdminService.deleteEdge(id);
        return Result.ok(null);
    }

    @GetMapping("/realtime")
    public Result<PageResult<RealtimeItem>> listRealtime(
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(guideAdminService.pageRealtime(targetType, status, current, size));
    }

    @PostMapping("/realtime")
    public Result<RealtimeItem> createRealtime(@Valid @RequestBody RealtimeSaveRequest request) {
        return Result.ok(guideAdminService.saveRealtime(null, request));
    }

    @PutMapping("/realtime/{id}")
    public Result<RealtimeItem> updateRealtime(@PathVariable Long id,
            @Valid @RequestBody RealtimeSaveRequest request) {
        return Result.ok(guideAdminService.saveRealtime(id, request));
    }

    @DeleteMapping("/realtime/{id}")
    public Result<Void> deleteRealtime(@PathVariable Long id) {
        guideAdminService.deleteRealtime(id);
        return Result.ok(null);
    }
}
