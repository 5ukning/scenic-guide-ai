package com.scenic.guide.modules.guide.dto;

/**
 * 计划 vs 实际逐段对比（api.yaml LegCompareItem）。
 */
public class LegCompareItem {

    /** 段序号 */
    private Integer seq;

    /** 段起点名称 */
    private String fromName;

    /** 段终点名称 */
    private String toName;

    /** 计划耗时（分钟） */
    private Integer plannedMin;

    /** 实际耗时（分钟），无打卡记录时为 null */
    private Integer actualMin;

    /** 实际是否超过计划 */
    private Boolean over;

    public Integer getSeq() {
        return seq;
    }

    public void setSeq(Integer seq) {
        this.seq = seq;
    }

    public String getFromName() {
        return fromName;
    }

    public void setFromName(String fromName) {
        this.fromName = fromName;
    }

    public String getToName() {
        return toName;
    }

    public void setToName(String toName) {
        this.toName = toName;
    }

    public Integer getPlannedMin() {
        return plannedMin;
    }

    public void setPlannedMin(Integer plannedMin) {
        this.plannedMin = plannedMin;
    }

    public Integer getActualMin() {
        return actualMin;
    }

    public void setActualMin(Integer actualMin) {
        this.actualMin = actualMin;
    }

    public Boolean getOver() {
        return over;
    }

    public void setOver(Boolean over) {
        this.over = over;
    }
}
