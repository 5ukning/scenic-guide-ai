package com.scenic.guide.modules.guide.dto;

/**
 * 加入下次清单请求（api.yaml WishlistRequest）。
 */
public class WishlistRequest {

    /** 节点 ID */
    private Long poiId;

    public Long getPoiId() {
        return poiId;
    }

    public void setPoiId(Long poiId) {
        this.poiId = poiId;
    }
}
