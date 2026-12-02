package com.scenic.guide.modules.knowledge.dto;

/**
 * 上传/重传结果，对应 api.yaml DocumentUploadResponse.data。
 */
public class DocumentUploadResult {

    private Long id;

    private Integer chunkCount;

    public DocumentUploadResult() {
    }

    public DocumentUploadResult(Long id, Integer chunkCount) {
        this.id = id;
        this.chunkCount = chunkCount;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getChunkCount() {
        return chunkCount;
    }

    public void setChunkCount(Integer chunkCount) {
        this.chunkCount = chunkCount;
    }
}
