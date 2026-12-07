package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;

/**
 * 下次清单项（api.yaml WishlistItem），对应 visit_wishlist。
 */
public class WishlistItem {

    /** 主键 */
    private Long id;

    /** 节点 ID */
    private Long poiId;

    /** 节点编号 */
    private String nodeCode;

    /** 节点名称 */
    private String name;

    /** 一句话讲解 */
    private String oneLine;

    /** 来源行程 */
    private Long sourceTripId;

    /** 加入时间 */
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

    public String getNodeCode() {
        return nodeCode;
    }

    public void setNodeCode(String nodeCode) {
        this.nodeCode = nodeCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getOneLine() {
        return oneLine;
    }

    public void setOneLine(String oneLine) {
        this.oneLine = oneLine;
    }

    public Long getSourceTripId() {
        return sourceTripId;
    }

    public void setSourceTripId(Long sourceTripId) {
        this.sourceTripId = sourceTripId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
