package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;

/**
 * 单档讲解（api.yaml PoiNoteItem）。
 */
public class PoiNoteItem {

    /** 主键 */
    private Long id;

    /** 节点 ID */
    private Long poiId;

    /** 档位：1/2/3 */
    private Integer level;

    /** 讲解正文 */
    private String text;

    /** 来源标注 */
    private String source;

    /** 创建时间 */
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPoiId() {
        return poiId;
    }

    public void setPoiId(Long poiId) {
        this.poiId = poiId;
    }

    public Integer getLevel() {
        return level;
    }

    public void setLevel(Integer level) {
        this.level = level;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
