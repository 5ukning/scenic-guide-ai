package com.scenic.guide.modules.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;
/**
 * 下次清单，对应 visit_wishlist 表。
 */
@TableName("visit_wishlist")
public class VisitWishlist {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 游客 ID */
    private Long visitorId;

    /** 节点 ID */
    private Long poiId;

    /** 来源行程 */
    private Long sourceTripId;

    /** 创建时间 */
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getVisitorId() {
        return visitorId;
    }

    public void setVisitorId(Long visitorId) {
        this.visitorId = visitorId;
    }

    public Long getPoiId() {
        return poiId;
    }

    public void setPoiId(Long poiId) {
        this.poiId = poiId;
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
