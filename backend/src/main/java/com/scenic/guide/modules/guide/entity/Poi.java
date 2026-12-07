package com.scenic.guide.modules.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;
/**
 * 导览节点，对应 poi 表（v2.0 路网底座）。
 */
@TableName("poi")
public class Poi {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 节点编号，如 E1/H1/P1 */
    private String nodeCode;

    /** 节点名称 */
    private String name;

    /** 类型：入口/枢纽/山峰/观景/水景/路段/设施/交通/岔口/地标/打卡点/终点 */
    private String type;

    /** 所属登山道，多值用分号分隔 */
    private String trail;

    /** 所属景区 */
    private String area;

    /** 海拔（米） */
    private BigDecimal elevM;

    /** 纬度 */
    private BigDecimal lat;

    /** 经度 */
    private BigDecimal lng;

    /** 坐标状态：POI/实测/待标定/待核实 */
    private String coordStatus;

    /** 置信度：高/中/低 */
    private String confidence;

    /** 来源说明 */
    private String sourceNote;

    /** 入口分组：OFFICIAL/EXTRA */
    private String entryGroup;

    /** 到达方式（入口专用） */
    private String transfer;

    /** 一句特征（入口选择页展示） */
    private String feature;

    /** 讲解一句话档 */
    private String noteLine;

    /** 讲解一段话档 */
    private String notePara;

    /** 讲解深度档 */
    private String noteDeep;

    /** 设施信息有效期（天） */
    private Integer ttlDays;

    /** 同类型内排序号 */
    private Integer sortNo;

    /** 状态：ENABLED/DISABLED */
    private String status;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getSourceNote() {
        return sourceNote;
    }

    public void setSourceNote(String sourceNote) {
        this.sourceNote = sourceNote;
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

    public Integer getTtlDays() {
        return ttlDays;
    }

    public void setTtlDays(Integer ttlDays) {
        this.ttlDays = ttlDays;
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

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
