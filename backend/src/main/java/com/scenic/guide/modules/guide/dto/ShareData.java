package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 分享卡（api.yaml ShareData）：只含成绩与归一化路线形状。
 */
public class ShareData {

    /** 行程 ID */
    private Long tripId;

    /** 分享卡标题 */
    private String title;

    /** 开始时间 */
    private LocalDateTime startAt;

    /** 结束时间 */
    private LocalDateTime endAt;

    /** 是否完成 */
    private Boolean completed;

    /** 四数字 */
    private SummaryStat stats;

    /** 到达节点数 */
    private Integer nodeCount;

    /** 归一化路线形状 */
    private List<ShareRoutePoint> routeShape;

    /** 口径说明 */
    private String dataNote;

    public Long getTripId() {
        return tripId;
    }

    public void setTripId(Long tripId) {
        this.tripId = tripId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public void setStartAt(LocalDateTime startAt) {
        this.startAt = startAt;
    }

    public LocalDateTime getEndAt() {
        return endAt;
    }

    public void setEndAt(LocalDateTime endAt) {
        this.endAt = endAt;
    }

    public Boolean getCompleted() {
        return completed;
    }

    public void setCompleted(Boolean completed) {
        this.completed = completed;
    }

    public SummaryStat getStats() {
        return stats;
    }

    public void setStats(SummaryStat stats) {
        this.stats = stats;
    }

    public Integer getNodeCount() {
        return nodeCount;
    }

    public void setNodeCount(Integer nodeCount) {
        this.nodeCount = nodeCount;
    }

    public List<ShareRoutePoint> getRouteShape() {
        return routeShape;
    }

    public void setRouteShape(List<ShareRoutePoint> routeShape) {
        this.routeShape = routeShape;
    }

    public String getDataNote() {
        return dataNote;
    }

    public void setDataNote(String dataNote) {
        this.dataNote = dataNote;
    }
}
