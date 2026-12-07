package com.scenic.guide.modules.guide.dto;

import java.util.List;

/**
 * 节点讲解返回体（api.yaml PoiNoteData）。
 */
public class PoiNoteData {

    /** 节点 ID */
    private Long poiId;

    /** 节点编号 */
    private String nodeCode;

    /** 节点名称 */
    private String name;

    /** 讲解列表 */
    private List<PoiNoteItem> notes;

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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<PoiNoteItem> getNotes() {
        return notes;
    }

    public void setNotes(List<PoiNoteItem> notes) {
        this.notes = notes;
    }
}
