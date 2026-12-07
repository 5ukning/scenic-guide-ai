package com.scenic.guide.modules.guide.dto;

import java.math.BigDecimal;

/**
 * 分享卡路线形状点（api.yaml ShareData.routeShape），归一化到 0–100，不含经纬度。
 */
public class ShareRoutePoint {

    /** 相对横坐标 0–100 */
    private BigDecimal x;

    /** 相对纵坐标 0–100（海拔归一化） */
    private BigDecimal y;

    public BigDecimal getX() {
        return x;
    }

    public void setX(BigDecimal x) {
        this.x = x;
    }

    public BigDecimal getY() {
        return y;
    }

    public void setY(BigDecimal y) {
        this.y = y;
    }
}
