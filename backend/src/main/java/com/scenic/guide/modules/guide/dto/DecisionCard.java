package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 决策卡（api.yaml DecisionCard，F4）：只在枢纽白名单弹出，单次游览最多 3 张。
 */
public class DecisionCard {

    /** 节点 ID */
    private Long poiId;

    /** 枢纽节点编号 */
    private String nodeCode;

    /** 卡标题 */
    private String title;

    /** 弹卡原因（体力 / 时间 / 天气 / 封闭） */
    private String reason;

    /** 三选一：继续 / 折返 / 换线 */
    private List<DecisionOption> options;

    /** 本节点最晚下撤时刻 */
    private LocalDateTime latestRetreatAt;

    /** 距必须下撤还剩多少分钟，小于 30 时前端高亮报警 */
    private Integer remainingBeforeWarnMin;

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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public List<DecisionOption> getOptions() {
        return options;
    }

    public void setOptions(List<DecisionOption> options) {
        this.options = options;
    }

    public LocalDateTime getLatestRetreatAt() {
        return latestRetreatAt;
    }

    public void setLatestRetreatAt(LocalDateTime latestRetreatAt) {
        this.latestRetreatAt = latestRetreatAt;
    }

    public Integer getRemainingBeforeWarnMin() {
        return remainingBeforeWarnMin;
    }

    public void setRemainingBeforeWarnMin(Integer remainingBeforeWarnMin) {
        this.remainingBeforeWarnMin = remainingBeforeWarnMin;
    }
}
