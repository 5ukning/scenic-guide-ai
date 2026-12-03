package com.scenic.guide.modules.knowledge.dto;

import java.util.List;

/**
 * 文档详情 = DocumentItem + 切片列表，对应 api.yaml DocumentDetailResponse。
 */
public class DocumentDetail extends DocumentItem {

    private List<DocumentChunkItem> chunks;

    public List<DocumentChunkItem> getChunks() {
        return chunks;
    }

    public void setChunks(List<DocumentChunkItem> chunks) {
        this.chunks = chunks;
    }
}
