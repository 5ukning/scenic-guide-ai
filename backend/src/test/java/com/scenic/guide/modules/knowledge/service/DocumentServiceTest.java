package com.scenic.guide.modules.knowledge.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.common.PageResult;
import com.scenic.guide.modules.admin.mapper.AdminUserMapper;
import com.scenic.guide.modules.knowledge.dto.DocumentDetail;
import com.scenic.guide.modules.knowledge.dto.DocumentItem;
import com.scenic.guide.modules.knowledge.dto.DocumentUpdateRequest;
import com.scenic.guide.modules.knowledge.dto.DocumentUploadResult;
import com.scenic.guide.modules.knowledge.entity.KbChunk;
import com.scenic.guide.modules.knowledge.entity.KbDocument;
import com.scenic.guide.modules.knowledge.mapper.KbChunkMapper;
import com.scenic.guide.modules.knowledge.mapper.KbDocumentMapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * DocumentService 单测（T-V2-25）：上传校验（空文件/类型/大小）、解析失败落 FAILED、
 * 分类与状态流转校验、删除与重传边界。
 */
class DocumentServiceTest {

    private KbDocumentMapper documentMapper;
    private KbChunkMapper chunkMapper;
    private AdminUserMapper adminUserMapper;
    private TextExtractor textExtractor;
    private DocumentService documentService;

    /**
     * countChunks 用 {@code .select(...)} 拼查询，MyBatis-Plus 会在建 wrapper 时就解析列名，
     * 纯单测（无 Spring 容器）下需要先手工注册实体元信息，否则报「can not find lambda cache」。
     */
    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, KbDocument.class);
        TableInfoHelper.initTableInfo(assistant, KbChunk.class);
    }

    @BeforeEach
    void setUp() {
        documentMapper = mock(KbDocumentMapper.class);
        chunkMapper = mock(KbChunkMapper.class);
        adminUserMapper = mock(AdminUserMapper.class);
        textExtractor = mock(TextExtractor.class);
        documentService = new DocumentService(documentMapper, chunkMapper, adminUserMapper, textExtractor);
        when(chunkMapper.selectList(any())).thenReturn(List.of());
    }

    private MultipartFile file(String name, String content) {
        return new MockMultipartFile("file", name, "text/plain", content.getBytes(StandardCharsets.UTF_8));
    }

    private KbDocument document(long id, String status) {
        KbDocument document = new KbDocument();
        document.setId(id);
        document.setTitle("梧桐山简介");
        document.setCategory("景区介绍");
        document.setFileName("intro.md");
        document.setFileType("md");
        document.setStatus(status);
        return document;
    }

    @Test
    void uploadRejectsEmptyFile() {
        MultipartFile empty = new MockMultipartFile("file", "a.md", "text/plain", new byte[0]);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> documentService.upload(empty, null, null, "景区介绍"));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
        verify(documentMapper, never()).insert(any(KbDocument.class));
    }

    @Test
    void uploadRejectsUnsupportedExtension() {
        // 只收 txt / md / pdf：docx 需另装解析器，直接拒掉比「传上去解析失败」体验好
        BusinessException ex = assertThrows(BusinessException.class,
                () -> documentService.upload(file("攻略.docx", "x"), null, null, "景区介绍"));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
        assertTrue(ex.getMessage().contains("txt"));
    }

    @Test
    void uploadRejectsFileOverTenMegabytes() {
        byte[] big = new byte[10 * 1024 * 1024 + 1];
        MultipartFile tooBig = new MockMultipartFile("file", "big.md", "text/plain", big);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> documentService.upload(tooBig, null, null, "景区介绍"));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
    }

    @Test
    void uploadRejectsUnknownCategory() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> documentService.upload(file("a.md", "正文"), null, null, "随便写的分类"));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
    }

    @Test
    void uploadChunksAndMarksReady() throws Exception {
        // 两段短文会按 500 字上限聚合成一个切片（不是每段一个）
        when(textExtractor.extract(anyString(), anyString(), any())).thenReturn("第一段。\n\n第二段。");
        when(documentMapper.insert(any(KbDocument.class))).thenAnswer(invocation -> {
            invocation.<KbDocument>getArgument(0).setId(1L);
            return 1;
        });

        DocumentUploadResult result = documentService.upload(file("intro.md", "正文"), null, null, "景区介绍");

        assertEquals(Long.valueOf(1L), result.getId());
        assertEquals(Integer.valueOf(1), result.getChunkCount());
        verify(chunkMapper).insert(any(KbChunk.class));
        verify(documentMapper).updateById(any(KbDocument.class));
    }

    @Test
    void uploadMarksFailedWhenParserRejectsFormat() throws Exception {
        // 解析失败不抛错：落 FAILED，让用户走「重新上传」而不是看 500
        when(textExtractor.extract(anyString(), anyString(), any()))
                .thenThrow(new IllegalStateException("pdf 无文本层"));
        when(documentMapper.insert(any(KbDocument.class))).thenAnswer(invocation -> {
            invocation.<KbDocument>getArgument(0).setId(2L);
            return 1;
        });

        DocumentUploadResult result = documentService.upload(file("scan.pdf", "%PDF"), null, null, "景区介绍");

        assertEquals(Long.valueOf(2L), result.getId());
        assertEquals(Integer.valueOf(0), result.getChunkCount());
        verify(chunkMapper, never()).insert(any(KbChunk.class));
        verify(documentMapper).updateById(any(KbDocument.class));
    }

    @Test
    void uploadUsesFileNameAsTitleWhenTitleBlank() throws Exception {
        when(textExtractor.extract(anyString(), anyString(), any())).thenReturn("正文");
        when(documentMapper.insert(any(KbDocument.class))).thenAnswer(invocation -> {
            KbDocument saved = invocation.getArgument(0);
            saved.setId(3L);
            assertEquals("intro.md", saved.getTitle());
            assertEquals("md", saved.getFileType());
            return 1;
        });

        documentService.upload(file("intro.md", "正文"), "  ", null, "景区介绍");

        verify(documentMapper).insert(any(KbDocument.class));
    }

    @Test
    void listRejectsUnknownCategoryFilter() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> documentService.list("不存在的分类", 1, 10));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
    }

    @Test
    void listReturnsEmptyPageWithoutChunkQuery() {
        Page<KbDocument> page = new Page<>(1, 10);
        page.setRecords(List.of());
        page.setTotal(0);
        when(documentMapper.selectPage(any(), any())).thenReturn(page);

        PageResult<DocumentItem> result = documentService.list(null, 1, 10);

        assertTrue(result.getRecords().isEmpty());
        verify(chunkMapper, never()).selectList(any());
    }

    @Test
    void getThrowsWhenDocumentMissing() {
        when(documentMapper.selectById(404L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> documentService.get(404L));
    }

    @Test
    void getReturnsChunksInIndexOrder() {
        when(documentMapper.selectById(1L)).thenReturn(document(1L, "READY"));
        KbChunk chunk = new KbChunk();
        chunk.setId(9L);
        chunk.setDocumentId(1L);
        chunk.setChunkIndex(1);
        chunk.setContent("切片正文");
        when(chunkMapper.selectList(any())).thenReturn(List.of(chunk));

        DocumentDetail detail = documentService.get(1L);

        assertEquals("梧桐山简介", detail.getTitle());
        assertEquals(1, detail.getChunks().size());
        assertEquals("切片正文", detail.getChunks().get(0).getContent());
    }

    @Test
    void updateRejectsIllegalStatusTransition() {
        when(documentMapper.selectById(1L)).thenReturn(document(1L, "READY"));
        DocumentUpdateRequest request = new DocumentUpdateRequest();
        request.setStatus("PENDING");

        // READY 已建索引，不允许退回 PENDING（会与切片现状不一致）
        BusinessException ex = assertThrows(BusinessException.class,
                () -> documentService.update(1L, request));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
        verify(documentMapper, never()).updateById(any(KbDocument.class));
    }

    @Test
    void updateAllowsFailedToPendingRetry() {
        when(documentMapper.selectById(1L)).thenReturn(document(1L, "FAILED"));
        DocumentUpdateRequest request = new DocumentUpdateRequest();
        request.setStatus("PENDING");

        DocumentItem item = documentService.update(1L, request);

        assertEquals("PENDING", item.getStatus());
        verify(documentMapper).updateById(any(KbDocument.class));
    }

    @Test
    void updateRejectsUnknownCategory() {
        when(documentMapper.selectById(1L)).thenReturn(document(1L, "READY"));
        DocumentUpdateRequest request = new DocumentUpdateRequest();
        request.setCategory("野分类");

        assertThrows(BusinessException.class, () -> documentService.update(1L, request));
    }

    @Test
    void deleteRemovesChunksBeforeDocument() {
        when(documentMapper.selectById(1L)).thenReturn(document(1L, "READY"));

        documentService.delete(1L);

        verify(chunkMapper).delete(any());
        verify(documentMapper).deleteById(1L);
    }

    @Test
    void deleteThrowsWhenDocumentMissing() {
        when(documentMapper.selectById(404L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> documentService.delete(404L));
        verify(documentMapper, never()).deleteById(any(java.io.Serializable.class));
    }

    @Test
    void chunkTextAggregatesShortParagraphsUpToLimit() {
        List<String> chunks = documentService.chunkText("第一段\n\n第二段\n\n第三段");

        assertEquals(1, chunks.size());
        assertTrue(chunks.get(0).contains("第三段"));
    }

    @Test
    void chunkTextHardSplitsOverlongParagraph() {
        String paragraph = "山".repeat(1200);

        List<String> chunks = documentService.chunkText(paragraph);

        // 单段超 500 字硬切：500 + 500 + 200
        assertEquals(3, chunks.size());
        assertEquals(500, chunks.get(0).length());
        assertEquals(200, chunks.get(2).length());
    }

    @Test
    void chunkTextAcceptsCrLfAndBlankText() {
        assertEquals(1, documentService.chunkText("A段\r\n\r\nB段").size());
        assertTrue(documentService.chunkText("   ").isEmpty());
        assertTrue(documentService.chunkText(null).isEmpty());
    }

    @Test
    void reuploadRejectsNonFailedDocument() {
        when(documentMapper.selectById(1L)).thenReturn(document(1L, "READY"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> documentService.reupload(1L, file("a.md", "正文"), null, null, "景区介绍"));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
        verify(documentMapper, never()).updateById(any(KbDocument.class));
    }

    @Test
    void reuploadClearsOldChunksAndRebuilds() throws Exception {
        when(documentMapper.selectById(1L)).thenReturn(document(1L, "FAILED"));
        when(textExtractor.extract(anyString(), anyString(), any())).thenReturn("重传后的正文");

        DocumentUploadResult result =
                documentService.reupload(1L, file("intro.md", "正文"), null, null, "景区介绍");

        assertEquals(Long.valueOf(1L), result.getId());
        assertTrue(result.getChunkCount() >= 1);
        verify(chunkMapper).delete(any());
        // 一次落 PENDING（重传开始），一次落 READY（切片成功），共两次
        verify(documentMapper, org.mockito.Mockito.times(2)).updateById(any(KbDocument.class));
    }
}
