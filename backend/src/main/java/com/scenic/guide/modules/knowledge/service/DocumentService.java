package com.scenic.guide.modules.knowledge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.common.PageResult;
import com.scenic.guide.modules.admin.entity.AdminUser;
import com.scenic.guide.modules.admin.mapper.AdminUserMapper;
import com.scenic.guide.modules.knowledge.dto.DocumentChunkItem;
import com.scenic.guide.modules.knowledge.dto.DocumentDetail;
import com.scenic.guide.modules.knowledge.dto.DocumentItem;
import com.scenic.guide.modules.knowledge.dto.DocumentUpdateRequest;
import com.scenic.guide.modules.knowledge.dto.DocumentUploadResult;
import com.scenic.guide.modules.knowledge.entity.KbChunk;
import com.scenic.guide.modules.knowledge.entity.KbDocument;
import com.scenic.guide.modules.knowledge.mapper.KbChunkMapper;
import com.scenic.guide.modules.knowledge.mapper.KbDocumentMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 知识库文档业务逻辑：上传（解析 + 切片建索引）/ 分页查询 / 详情 / 元信息编辑 / 删除 / 重传。
 *
 * <p>切片规则：正文按段落聚合，单切片不超过 500 字；超长段落按 500 字硬切。
 * 解析失败不抛错，文档落 FAILED 状态，走 reupload 修复。</p>
 */
@Service
public class DocumentService {

    /** 契约约定：单文件不超过 10 MB。 */
    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;

    /** 契约约定：切片不超过 500 字。 */
    private static final int CHUNK_MAX_LENGTH = 500;

    /** 支持的文档分类，与 api.yaml DocumentCategory 枚举一致。 */
    private static final Set<String> CATEGORIES = Set.of("景区介绍", "游览路线", "历史文化", "服务设施", "常见问题");

    /** 文档解析状态。 */
    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_READY = "READY";
    private static final String STATUS_FAILED = "FAILED";

    private final KbDocumentMapper documentMapper;
    private final KbChunkMapper chunkMapper;
    private final AdminUserMapper adminUserMapper;
    private final TextExtractor textExtractor;

    public DocumentService(KbDocumentMapper documentMapper, KbChunkMapper chunkMapper,
                           AdminUserMapper adminUserMapper, TextExtractor textExtractor) {
        this.documentMapper = documentMapper;
        this.chunkMapper = chunkMapper;
        this.adminUserMapper = adminUserMapper;
        this.textExtractor = textExtractor;
    }

    /** 上传文档并自动切片建索引，对应 api.yaml uploadKnowledgeDocument。 */
    @Transactional
    public DocumentUploadResult upload(MultipartFile file, String title, String source, String category) {
        validateFile(file);
        validateCategory(category);

        LocalDateTime now = LocalDateTime.now();
        KbDocument document = new KbDocument();
        document.setTitle(resolveTitle(title, file.getOriginalFilename()));
        document.setCategory(category);
        document.setFileName(file.getOriginalFilename());
        document.setFileType(fileTypeOf(file.getOriginalFilename()));
        document.setStatus(STATUS_PENDING);
        document.setUploaderId(currentAdminId());
        document.setCreatedAt(now);
        document.setUpdatedAt(now);
        documentMapper.insert(document);

        int chunkCount = parseAndChunk(document, file, source);
        return new DocumentUploadResult(document.getId(), chunkCount);
    }

    /** 分页查询，category 可选筛选，对应 api.yaml listKnowledgeDocuments。 */
    public PageResult<DocumentItem> list(String category, int current, int size) {
        if (StringUtils.hasText(category)) {
            validateCategory(category);
        }
        LambdaQueryWrapper<KbDocument> wrapper = new LambdaQueryWrapper<KbDocument>()
                .eq(StringUtils.hasText(category), KbDocument::getCategory, category)
                .orderByDesc(KbDocument::getId);
        Page<KbDocument> page = documentMapper.selectPage(new Page<>(current, size), wrapper);

        Map<Long, Long> chunkCounts = countChunks(page.getRecords());
        List<DocumentItem> records = page.getRecords().stream()
                .map(doc -> toItem(doc, chunkCounts.getOrDefault(doc.getId(), 0L).intValue()))
                .toList();
        return PageResult.of(records, page.getTotal(), current, size);
    }

    /** 文档详情（含切片列表，按 chunkIndex 升序），对应 api.yaml getKnowledgeDocument。 */
    public DocumentDetail get(Long id) {
        KbDocument document = requireDocument(id);
        List<DocumentChunkItem> chunks = chunkMapper.selectList(
                        new LambdaQueryWrapper<KbChunk>()
                                .eq(KbChunk::getDocumentId, id)
                                .orderByAsc(KbChunk::getChunkIndex))
                .stream().map(this::toChunkItem).toList();
        DocumentDetail detail = new DocumentDetail();
        fillItem(detail, document, chunks.size());
        detail.setChunks(chunks);
        return detail;
    }

    /** 编辑元信息，不重建切片；校验 status 合法流转，对应 api.yaml updateKnowledgeDocument。 */
    public DocumentItem update(Long id, DocumentUpdateRequest request) {
        KbDocument document = requireDocument(id);
        if (StringUtils.hasText(request.getTitle())) {
            document.setTitle(request.getTitle());
        }
        if (StringUtils.hasText(request.getCategory())) {
            validateCategory(request.getCategory());
            document.setCategory(request.getCategory());
        }
        if (StringUtils.hasText(request.getStatus())) {
            validateStatusTransition(document.getStatus(), request.getStatus());
            document.setStatus(request.getStatus());
        }
        document.setUpdatedAt(LocalDateTime.now());
        documentMapper.updateById(document);
        return toItem(document, countChunks(List.of(document)).getOrDefault(id, 0L).intValue());
    }

    /** 删除文档及其全部切片，对应 api.yaml deleteKnowledgeDocument。 */
    @Transactional
    public void delete(Long id) {
        requireDocument(id);
        chunkMapper.delete(new LambdaQueryWrapper<KbChunk>().eq(KbChunk::getDocumentId, id));
        documentMapper.deleteById(id);
    }

    /** 重新上传（仅 FAILED），复用原记录、清空旧切片后重建，对应 api.yaml reuploadKnowledgeDocument。 */
    @Transactional
    public DocumentUploadResult reupload(Long id, MultipartFile file, String title, String source, String category) {
        KbDocument document = requireDocument(id);
        if (!STATUS_FAILED.equals(document.getStatus())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "仅 FAILED 状态的文档可重新上传");
        }
        validateFile(file);
        validateCategory(category);

        // 元信息覆盖（未填项保留原值）
        document.setTitle(resolveTitle(title, file.getOriginalFilename()));
        if (StringUtils.hasText(category)) {
            document.setCategory(category);
        }
        document.setFileName(file.getOriginalFilename());
        document.setFileType(fileTypeOf(file.getOriginalFilename()));
        document.setStatus(STATUS_PENDING);
        document.setUpdatedAt(LocalDateTime.now());
        documentMapper.updateById(document);

        chunkMapper.delete(new LambdaQueryWrapper<KbChunk>().eq(KbChunk::getDocumentId, id));
        int chunkCount = parseAndChunk(document, file, source);
        return new DocumentUploadResult(document.getId(), chunkCount);
    }

    // ---------- 内部逻辑 ----------

    /**
     * 解析正文并切片入库：成功置 READY；解析失败置 FAILED（chunkCount=0），不抛错。
     */
    private int parseAndChunk(KbDocument document, MultipartFile file, String source) {
        String text;
        try {
            text = textExtractor.extract(document.getFileType(), document.getFileName(), file.getInputStream());
        } catch (IOException e) {
            throw new IllegalStateException("读取文件失败: " + document.getFileName(), e);
        } catch (IllegalStateException e) {
            document.setStatus(STATUS_FAILED);
            document.setUpdatedAt(LocalDateTime.now());
            documentMapper.updateById(document);
            return 0;
        }

        String resolvedSource = StringUtils.hasText(source) ? source : document.getTitle();
        List<String> pieces = chunkText(text);
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < pieces.size(); i++) {
            KbChunk chunk = new KbChunk();
            chunk.setDocumentId(document.getId());
            chunk.setChunkIndex(i);
            chunk.setContent(pieces.get(i));
            chunk.setSource(resolvedSource);
            chunk.setCreatedAt(now);
            chunkMapper.insert(chunk);
        }

        document.setStatus(STATUS_READY);
        document.setUpdatedAt(now);
        documentMapper.updateById(document);
        return pieces.size();
    }

    /**
     * 切片：按段落聚合到不超过 500 字；单段超 500 字时硬切。
     */
    List<String> chunkText(String text) {
        List<String> result = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return result;
        }
        String[] paragraphs = text.replace("\r\n", "\n").split("\n{2,}");
        StringBuilder buffer = new StringBuilder();
        for (String paragraph : paragraphs) {
            String trimmed = paragraph.strip();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.length() > CHUNK_MAX_LENGTH) {
                flushBuffer(result, buffer);
                for (int start = 0; start < trimmed.length(); start += CHUNK_MAX_LENGTH) {
                    result.add(trimmed.substring(start, Math.min(start + CHUNK_MAX_LENGTH, trimmed.length())));
                }
                continue;
            }
            if (buffer.length() + trimmed.length() + (buffer.isEmpty() ? 0 : 1) > CHUNK_MAX_LENGTH) {
                flushBuffer(result, buffer);
            }
            if (!buffer.isEmpty()) {
                buffer.append('\n');
            }
            buffer.append(trimmed);
        }
        flushBuffer(result, buffer);
        return result;
    }

    private void flushBuffer(List<String> result, StringBuilder buffer) {
        if (!buffer.isEmpty()) {
            result.add(buffer.toString());
            buffer.setLength(0);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "文件不能为空");
        }
        String fileName = file.getOriginalFilename();
        if (!StringUtils.hasText(fileName)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "文件名不能为空");
        }
        String type = fileTypeOf(fileName);
        if (!"txt".equals(type) && !"md".equals(type) && !"pdf".equals(type)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "仅支持 txt / md / pdf 文件");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "文件大小不能超过 10 MB");
        }
    }

    private void validateCategory(String category) {
        if (StringUtils.hasText(category) && !CATEGORIES.contains(category)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "文档分类不合法: " + category);
        }
    }

    private void validateStatusTransition(String from, String to) {
        boolean allowed = from.equals(to)
                || (STATUS_PENDING.equals(from) && STATUS_READY.equals(to))
                || (STATUS_PENDING.equals(from) && STATUS_FAILED.equals(to))
                || (STATUS_FAILED.equals(from) && STATUS_PENDING.equals(to));
        if (!allowed) {
            throw new BusinessException(ErrorCode.PARAM_ERROR,
                    "非法状态流转: " + from + " -> " + to);
        }
    }

    private String resolveTitle(String title, String fileName) {
        return StringUtils.hasText(title) ? title : fileName;
    }

    private String fileTypeOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        String ext = dot >= 0 ? fileName.substring(dot + 1) : "";
        return ext.toLowerCase(Locale.ROOT);
    }

    /** 当前登录管理员 ID：从 SecurityContext 取 username 反查 admin_user。 */
    private Long currentAdminId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !StringUtils.hasText(authentication.getName())) {
            return null;
        }
        AdminUser user = adminUserMapper.selectOne(
                new LambdaQueryWrapper<AdminUser>().eq(AdminUser::getUsername, authentication.getName()));
        return user == null ? null : user.getId();
    }

    private KbDocument requireDocument(Long id) {
        KbDocument document = documentMapper.selectById(id);
        if (document == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "文档不存在");
        }
        return document;
    }

    private Map<Long, Long> countChunks(List<KbDocument> documents) {
        if (documents.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = documents.stream().map(KbDocument::getId).toList();
        return chunkMapper.selectList(
                        new LambdaQueryWrapper<KbChunk>()
                                .in(KbChunk::getDocumentId, ids)
                                .select(KbChunk::getDocumentId))
                .stream()
                .collect(Collectors.groupingBy(KbChunk::getDocumentId, Collectors.counting()));
    }

    private DocumentItem toItem(KbDocument document, int chunkCount) {
        DocumentItem item = new DocumentItem();
        fillItem(item, document, chunkCount);
        return item;
    }

    private void fillItem(DocumentItem item, KbDocument document, int chunkCount) {
        item.setId(document.getId());
        item.setTitle(document.getTitle());
        item.setCategory(document.getCategory());
        item.setFileName(document.getFileName());
        item.setFileType(document.getFileType());
        item.setStatus(document.getStatus());
        item.setUploaderId(document.getUploaderId());
        item.setChunkCount(chunkCount);
        item.setCreatedAt(document.getCreatedAt());
        item.setUpdatedAt(document.getUpdatedAt());
    }

    private DocumentChunkItem toChunkItem(KbChunk chunk) {
        DocumentChunkItem item = new DocumentChunkItem();
        item.setId(chunk.getId());
        item.setChunkIndex(chunk.getChunkIndex());
        item.setContent(chunk.getContent());
        item.setSource(chunk.getSource());
        item.setCreatedAt(chunk.getCreatedAt());
        return item;
    }
}
