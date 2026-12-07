package com.scenic.guide.modules.guide.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 节点维护请求，对应 api.yaml PoiSaveRequest。
 *
 * <p>字段与 poi 表一一对应；三档讲解（noteLine / notePara / noteDeep）在服务层落到
 * poi_note 的三行（level 1/2/3），poi 表内联列同步更新，保证节点卡的兜底路径也一致。</p>
 */
public class PoiSaveRequest {

    @NotBlank(message = "节点编号不能为空")
    @Size(max = 8, message = "节点编号最长 8 位")
    private String nodeCode;

    @NotBlank(message = "节点名称不能为空")
    @Size(max = 64, message = "节点名称最长 64 字")
    private String name;

    @NotBlank(message = "节点类型不能为空")
    private String type;

    @Size(max = 64)
    private String trail;

    @Size(max = 32)
    private String area;

    private BigDecimal elevM;

    private BigDecimal lat;

    private BigDecimal lng;

    private String coordStatus;

    private String confidence;

    /** 入口分组：OFFICIAL / EXTRA；非入口必须为 null。 */
    private String entryGroup;

    @Size(max = 128)
    private String transfer;

    @Size(max = 128)
    private String feature;

    /** 一句话讲解档（≤30 字）。 */
    @Size(max = 64, message = "一句话讲解最长 64 字")
    private String noteLine;

    /** 一段话讲解档（80–120 字）。 */
    @Size(max = 255, message = "一段话讲解最长 255 字")
    private String notePara;

    /** 深度讲解档（300 字以上）。 */
    private String noteDeep;

    private Integer sortNo;

    private String status;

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

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTrail() {
        return trail;
    }

    public void setTrail(String trail) {
        this.trail = trail;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public BigDecimal getElevM() {
        return elevM;
    }

    public void setElevM(BigDecimal elevM) {
        this.elevM = elevM;
    }

    public BigDecimal getLat() {
        return lat;
    }

    public void setLat(BigDecimal lat) {
        this.lat = lat;
    }

    public BigDecimal getLng() {
        return lng;
    }

    public void setLng(BigDecimal lng) {
        this.lng = lng;
    }

    public String getCoordStatus() {
        return coordStatus;
    }

    public void setCoordStatus(String coordStatus) {
        this.coordStatus = coordStatus;
    }

    public String getConfidence() {
        return confidence;
    }

    public void setConfidence(String confidence) {
        this.confidence = confidence;
    }

    public String getEntryGroup() {
        return entryGroup;
    }

    public void setEntryGroup(String entryGroup) {
        this.entryGroup = entryGroup;
    }

    public String getTransfer() {
        return transfer;
    }

    public void setTransfer(String transfer) {
        this.transfer = transfer;
    }

    public String getFeature() {
        return feature;
    }

    public void setFeature(String feature) {
        this.feature = feature;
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

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
