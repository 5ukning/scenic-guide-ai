package com.scenic.guide.modules.guide.dto;

import java.util.List;

/**
 * 节点详情（api.yaml PoiDetail）：摘要 + 三档讲解 + 前后路段 + 附近设施。
 */
public class PoiDetail extends PoiItem {

    /** 一句话讲解档 */
    private String noteLine;

    /** 一段话讲解档 */
    private String notePara;

    /** 深度讲解档 */
    private String noteDeep;

    /** 三档讲解及来源，按 level 升序 */
    private List<PoiNoteItem> notes;

    /** 入边（上一条路段） */
    private EdgeItem prevEdge;

    /** 出边（下一条路段） */
    private EdgeItem nextEdge;

    /** 附近设施标记 */
    private List<FacilityItem> facilities;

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

    public List<PoiNoteItem> getNotes() {
        return notes;
    }

    public void setNotes(List<PoiNoteItem> notes) {
        this.notes = notes;
    }

    public EdgeItem getPrevEdge() {
        return prevEdge;
    }

    public void setPrevEdge(EdgeItem prevEdge) {
        this.prevEdge = prevEdge;
    }

    public EdgeItem getNextEdge() {
        return nextEdge;
    }

    public void setNextEdge(EdgeItem nextEdge) {
        this.nextEdge = nextEdge;
    }

    public List<FacilityItem> getFacilities() {
        return facilities;
    }

    public void setFacilities(List<FacilityItem> facilities) {
        this.facilities = facilities;
    }
}
