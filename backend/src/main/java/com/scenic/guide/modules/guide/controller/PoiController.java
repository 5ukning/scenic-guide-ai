package com.scenic.guide.modules.guide.controller;

import com.scenic.guide.common.Result;
import com.scenic.guide.modules.guide.dto.PoiDetail;
import com.scenic.guide.modules.guide.dto.PoiEntryItem;
import com.scenic.guide.modules.guide.dto.PoiHighlightItem;
import com.scenic.guide.modules.guide.dto.PoiNoteData;
import com.scenic.guide.modules.guide.service.PoiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 节点与入口只读接口，对应 api.yaml 的 listPoiEntries / getPoiDetail / listPoiNotes。
 */
@RestController
@RequestMapping("/api/poi")
public class PoiController {

    private final PoiService poiService;

    public PoiController(PoiService poiService) {
        this.poiService = poiService;
    }

    @GetMapping("/entries")
    public Result<List<PoiEntryItem>> entries(
            @RequestParam(required = false) String entryGroup,
            @RequestParam(required = false) String area) {
        return Result.ok(poiService.entries(entryGroup, area));
    }

    @GetMapping("/highlights")
    public Result<List<PoiHighlightItem>> highlights() {
        return Result.ok(poiService.highlights());
    }

    @GetMapping("/{id}")
    public Result<PoiDetail> detail(@PathVariable Long id) {
        return Result.ok(poiService.detail(id));
    }

    @GetMapping("/{id}/notes")
    public Result<PoiNoteData> notes(
            @PathVariable Long id,
            @RequestParam(required = false) Integer level) {
        return Result.ok(poiService.notesOf(id, level));
    }
}
