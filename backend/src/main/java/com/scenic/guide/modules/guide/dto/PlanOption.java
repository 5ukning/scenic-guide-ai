package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 方案卡（api.yaml PlanOption）。
 */
public class PlanOption {

    /** 方案键 */
    private String optionKey;

    /** 方案名 */
    private String name;

    /** 总里程（米） */
    private Integer totalDistanceM;

    /** 预计耗时（分钟） */
    private Integer totalDurationMin;

    /** 累计爬升（米） */
    private Integer totalAscentM;

    /** 适合人群 */
    private List<String> suitable;

    /** 关键节点名称 */
    private List<String> keyNodes;

    /** 风险提示 */
    private List<String> risks;

    /** 是否可选 */
    private Boolean available;

    /** 不可选原因 */
    private String reason;

    /** 目标节点 ID */
    private Long targetId;

    /** 出口节点 ID */
    private Long exitId;

    /** 最晚下撤时刻 */
    private LocalDateTime latestRetreatAt;

    public String getOptionKey() {
        return optionKey;
    }

    public void setOptionKey(String optionKey) {
        this.optionKey = optionKey;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getTotalDistanceM() {
        return totalDistanceM;
    }

    public void setTotalDistanceM(Integer totalDistanceM) {
        this.totalDistanceM = totalDistanceM;
    }

    public Integer getTotalDurationMin() {
        return totalDurationMin;
    }

    public void setTotalDurationMin(Integer totalDurationMin) {
        this.totalDurationMin = totalDurationMin;
    }

    public Integer getTotalAscentM() {
        return totalAscentM;
    }

    public void setTotalAscentM(Integer totalAscentM) {
        this.totalAscentM = totalAscentM;
    }

    public List<String> getSuitable() {
        return suitable;
    }

    public void setSuitable(List<String> suitable) {
        this.suitable = suitable;
    }

    public List<String> getKeyNodes() {
        return keyNodes;
    }

    public void setKeyNodes(List<String> keyNodes) {
        this.keyNodes = keyNodes;
    }

    public List<String> getRisks() {
        return risks;
    }

    public void setRisks(List<String> risks) {
        this.risks = risks;
    }

    public Boolean getAvailable() {
        return available;
    }

    public void setAvailable(Boolean available) {
        this.available = available;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public Long getExitId() {
        return exitId;
    }

    public void setExitId(Long exitId) {
        this.exitId = exitId;
    }

    public LocalDateTime getLatestRetreatAt() {
        return latestRetreatAt;
    }

    public void setLatestRetreatAt(LocalDateTime latestRetreatAt) {
        this.latestRetreatAt = latestRetreatAt;
    }
}
