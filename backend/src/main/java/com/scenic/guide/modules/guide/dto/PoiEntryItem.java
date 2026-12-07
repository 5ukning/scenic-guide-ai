package com.scenic.guide.modules.guide.dto;

import java.math.BigDecimal;

/**
 * 入口摘要（api.yaml PoiEntryItem），仅 type=入口 的节点。
 */
public class PoiEntryItem {

    /** 节点 ID */
    private Long id;

    /** 节点编号 */
    private String nodeCode;

    /** 节点名称 */
    private String name;

    /** 类型 */
    private String type;

    /** 入口分组：OFFICIAL/EXTRA */
    private String entryGroup;

    /** 所属景区 */
    private String area;

    /** 所属登山道 */
    private String trail;

    /** 海拔（米） */
    private BigDecimal elevM;

    /** 纬度 */
    private BigDecimal lat;

    /** 经度 */
    private BigDecimal lng;

    /** 坐标状态 */
    private String coordStatus;

    /** 到达方式 */
    private String transfer;

    /** 一句特征 */
    private String feature;

    /** 排序号 */
    private Integer sortNo;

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

    public String getEntryGroup() {
        return entryGroup;
    }

    public void setEntryGroup(String entryGroup) {
        this.entryGroup = entryGroup;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getTrail() {
        return trail;
    }

    public void setTrail(String trail) {
        this.trail = trail;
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

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }
}
