package com.scenic.guide.modules.knowledge.controller;

import com.scenic.guide.common.PageResult;
import com.scenic.guide.common.Result;
import com.scenic.guide.modules.knowledge.dto.FaqImportResult;
import com.scenic.guide.modules.knowledge.dto.FaqItem;
import com.scenic.guide.modules.knowledge.dto.FaqSaveRequest;
import com.scenic.guide.modules.knowledge.service.FaqService;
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
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * FAQ 接口入口，对应 api.yaml 的 listFaqs / getFaq / createFaq / updateFaq / deleteFaq。
 */
@RestController
@RequestMapping("/api/knowledge/faqs")
@Validated
public class FaqController {

    private final FaqService faqService;

    public FaqController(FaqService faqService) {
        this.faqService = faqService;
    }

    @GetMapping
    public Result<PageResult<FaqItem>> list(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码从 1 开始") int current,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页条数至少为 1") @Max(value = 100, message = "每页条数最多 100") int size) {
        return Result.ok(faqService.list(current, size));
    }

    @GetMapping("/{id}")
    public Result<FaqItem> get(@PathVariable Long id) {
        return Result.ok(faqService.get(id));
    }

    @PostMapping
    public Result<FaqItem> create(@Valid @RequestBody FaqSaveRequest request) {
        return Result.ok(faqService.create(request));
    }

    @PutMapping("/{id}")
    public Result<FaqItem> update(@PathVariable Long id, @Valid @RequestBody FaqSaveRequest request) {
        return Result.ok(faqService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        faqService.delete(id);
        return Result.ok();
    }

    @PostMapping("/import")
    public Result<FaqImportResult> importFaqs(@RequestPart("file") MultipartFile file) {
        return Result.ok(faqService.importFaqs(file));
    }
}
