package com.scenic.guide.modules.guide.dto;

import java.util.List;

/**
 * 成绩单返回体（api.yaml SummaryData，F8）。
 */
public class SummaryData {

    /** 行程 ID */
    private Long tripId;

    /** 是否达成计划目标 */
    private Boolean completed;

    /** 四数字 */
    private SummaryStat stats;

    /** 剖面点，按累计里程升序 */
    private List<ProfilePoint> profile;

    /** 计划 vs 实际 */
    private List<LegCompareItem> legCompare;

    /** 变更记录 */
    private List<PlanChangeItem> changes;

    /** 遗漏节点 */
    private List<MissedItem> missed;

    /** 下次推荐（按完成度与用时比值分档） */
    private String nextSuggestion;

    /** 数据口径说明 */
    private String dataNote;

    public Long getTripId() {
        return tripId;
    }

    public void setTripId(Long tripId) {
        this.tripId = tripId;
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

    public List<ProfilePoint> getProfile() {
        return profile;
    }

    public void setProfile(List<ProfilePoint> profile) {
        this.profile = profile;
    }

    public List<LegCompareItem> getLegCompare() {
        return legCompare;
    }

    public void setLegCompare(List<LegCompareItem> legCompare) {
        this.legCompare = legCompare;
    }

    public List<PlanChangeItem> getChanges() {
        return changes;
    }

    public void setChanges(List<PlanChangeItem> changes) {
        this.changes = changes;
    }

    public List<MissedItem> getMissed() {
        return missed;
    }

    public void setMissed(List<MissedItem> missed) {
        this.missed = missed;
    }

    public String getNextSuggestion() {
        return nextSuggestion;
    }

    public void setNextSuggestion(String nextSuggestion) {
        this.nextSuggestion = nextSuggestion;
    }

    public String getDataNote() {
        return dataNote;
    }

    public void setDataNote(String dataNote) {
        this.dataNote = dataNote;
    }
}
