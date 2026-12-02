package com.scenic.guide.modules.knowledge.controller;

import com.scenic.guide.common.PageResult;
import com.scenic.guide.common.Result;
import com.scenic.guide.modules.knowledge.dto.DocumentDetail;
import com.scenic.guide.modules.knowledge.dto.DocumentItem;
import com.scenic.guide.modules.knowledge.dto.DocumentUpdateRequest;
import com.scenic.guide.modules.knowledge.dto.DocumentUploadResult;
import com.scenic.guide.modules.knowledge.service.DocumentService;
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
 * 知识库文档接口入口，对应 api.yaml 的 uploadKnowledgeDocument / listKnowledgeDocuments /
 * getKnowledgeDocument / updateKnowledgeDocument / deleteKnowledgeDocument / reuploadKnowledgeDocument。
 */
@RestController
@RequestMapping("/api/knowledge/documents")
@Validated
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping
    public Result<DocumentUploadResult> upload(
            @RequestPart("file") MultipartFile file,
            @RequestPart(value = "title", required = false) String title,
            @RequestPart(value = "source", required = false) String source,
            @RequestPart(value = "category", required = false) String category) {
        return Result.ok(documentService.upload(file, title, source, category));
    }

    @GetMapping
    public Result<PageResult<DocumentItem>> list(
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码从 1 开始") int current,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页条数至少为 1") @Max(value = 100, message = "每页条数最多 100") int size) {
        return Result.ok(documentService.list(category, current, size));
    }

    @GetMapping("/{id}")
    public Result<DocumentDetail> get(@PathVariable Long id) {
        return Result.ok(documentService.get(id));
    }

    @PutMapping("/{id}")
    public Result<DocumentItem> update(@PathVariable Long id, @Valid @RequestBody DocumentUpdateRequest request) {
        return Result.ok(documentService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        documentService.delete(id);
        return Result.ok();
    }

    @PostMapping("/{id}/reupload")
    public Result<DocumentUploadResult> reupload(
            @PathVariable Long id,
            @RequestPart("file") MultipartFile file,
            @RequestPart(value = "title", required = false) String title,
            @RequestPart(value = "source", required = false) String source,
            @RequestPart(value = "category", required = false) String category) {
        return Result.ok(documentService.reupload(id, file, title, source, category));
    }
}
