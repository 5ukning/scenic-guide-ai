package com.scenic.guide.modules.chat.dto;

/**
 * 回答来源片段，对应 api.yaml SourceRef。
 * 知识库命中时 chunkId / documentTitle 有值；FAQ 命中时二者为空。
 */
public class SourceRef {

    private Long chunkId;

    private String documentTitle;

    private String source;

    private String snippet;

    public SourceRef() {
    }

    public SourceRef(Long chunkId, String documentTitle, String source, String snippet) {
        this.chunkId = chunkId;
        this.documentTitle = documentTitle;
        this.source = source;
        this.snippet = snippet;
    }

    /** FAQ 来源构造：chunkId / documentTitle 为空，source 取问题、snippet 取答案。 */
    public static SourceRef ofFaq(String question, String answer) {
        return new SourceRef(null, null, question, answer);
    }

    public Long getChunkId() {
        return chunkId;
    }

    public void setChunkId(Long chunkId) {
        this.chunkId = chunkId;
    }

    public String getDocumentTitle() {
        return documentTitle;
    }

    public void setDocumentTitle(String documentTitle) {
        this.documentTitle = documentTitle;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getSnippet() {
        return snippet;
    }

    public void setSnippet(String snippet) {
        this.snippet = snippet;
    }
}
