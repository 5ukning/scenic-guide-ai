package com.scenic.guide.modules.guide.dto;

import java.math.BigDecimal;

/**
 * 节点卡数据（api.yaml ProgressData.nodeCard，F3/F9）。
 */
public class NodeCard {

    /** 节点编号 */
    private String nodeCode;

    /** 节点名称 */
    private String name;

    /** 海拔（米） */
    private BigDecimal elevM;

    /** 一句话讲解 */
    private String noteLine;

    /** 一段话讲解 */
    private String notePara;

    /** 深度讲解 */
    private String noteDeep;

    /** 本段计划耗时（分钟） */
    private Integer plannedSegmentMin;

    /** 本段实际耗时（分钟） */
    private Integer actualSegmentMin;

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

    public BigDecimal getElevM() {
        return elevM;
    }

    public void setElevM(BigDecimal elevM) {
        this.elevM = elevM;
    }

    public String getNoteLine() {
        return noteLine;
    }

    public void setNoteLine(String noteLine) {
        this.noteLine = noteLine;
    }

    public String getNotePara() {
        return notePara;
    }

    public void setNotePara(String notePara) {
        this.notePara = notePara;
    }

    public String getNoteDeep() {
        return noteDeep;
    }

    public void setNoteDeep(String noteDeep) {
        this.noteDeep = noteDeep;
    }

    public Integer getPlannedSegmentMin() {
        return plannedSegmentMin;
    }

    public void setPlannedSegmentMin(Integer plannedSegmentMin) {
        this.plannedSegmentMin = plannedSegmentMin;
    }

    public Integer getActualSegmentMin() {
        return actualSegmentMin;
    }

    public void setActualSegmentMin(Integer actualSegmentMin) {
        this.actualSegmentMin = actualSegmentMin;
    }
}
