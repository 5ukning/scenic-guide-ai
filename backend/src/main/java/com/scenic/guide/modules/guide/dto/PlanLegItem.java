package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;

/**
 * 计划分段（api.yaml PlanLegItem），路线条按 seq 升序渲染。
 */
public class PlanLegItem {

    /** 段序号 */
    private Integer seq;

    /** 起点节点 ID */
    private Long fromPoiId;

    /** 起点名称 */
    private String fromPoi;

    /** 起点编号 */
    private String fromCode;

    /** 终点节点 ID */
    private Long toPoiId;

    /** 终点名称 */
    private String toPoi;

    /** 终点编号 */
    private String toCode;

    /** 分段里程 */
    private Integer distanceM;

    /** 分段爬升 */
    private Integer ascentM;

    /** 分段耗时 */
    private Integer durationMin;

    /** 预计到达时刻 */
    private LocalDateTime arriveAt;

    public Integer getSeq() {
        return seq;
    }

    public void setSeq(Integer seq) {
        this.seq = seq;
    }

    public Long getFromPoiId() {
        return fromPoiId;
    }

    public void setFromPoiId(Long fromPoiId) {
        this.fromPoiId = fromPoiId;
    }

    public String getFromPoi() {
        return fromPoi;
    }

    public void setFromPoi(String fromPoi) {
        this.fromPoi = fromPoi;
    }

    public String getFromCode() {
        return fromCode;
    }

    public void setFromCode(String fromCode) {
        this.fromCode = fromCode;
    }

    public Long getToPoiId() {
        return toPoiId;
    }

    public void setToPoiId(Long toPoiId) {
        this.toPoiId = toPoiId;
    }

    public String getToPoi() {
        return toPoi;
    }

    public void setToPoi(String toPoi) {
        this.toPoi = toPoi;
    }

    public String getToCode() {
        return toCode;
    }

    public void setToCode(String toCode) {
        this.toCode = toCode;
    }

    public Integer getDistanceM() {
        return distanceM;
    }

    public void setDistanceM(Integer distanceM) {
        this.distanceM = distanceM;
    }

    public Integer getAscentM() {
        return ascentM;
    }

    public void setAscentM(Integer ascentM) {
        this.ascentM = ascentM;
    }

    public Integer getDurationMin() {
        return durationMin;
    }

    public void setDurationMin(Integer durationMin) {
        this.durationMin = durationMin;
    }

    public LocalDateTime getArriveAt() {
        return arriveAt;
    }

    public void setArriveAt(LocalDateTime arriveAt) {
        this.arriveAt = arriveAt;
    }
}
