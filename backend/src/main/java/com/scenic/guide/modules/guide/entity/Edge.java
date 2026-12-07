package com.scenic.guide.modules.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;
/**
 * 路网分段，对应 edge 表（按段存，不按路线存）。
 */
@TableName("edge")
public class Edge {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 起点节点 ID */
    private Long fromPoiId;

    /** 终点节点 ID */
    private Long toPoiId;

    /** 路段名称 */
    private String name;

    /** 分段里程（米） */
    private Integer distanceM;

    /** 分段爬升（米） */
    private Integer ascentM;

    /** 分段下降（米） */
    private Integer descentM;

    /** 分段耗时（分钟，上行口径） */
    private Integer durationMin;

    /** 路面：PAVED/STEP/DIRT/MIXED */
    private String surface;

    /** 难度 1-5 */
    private Integer difficulty;

    /** 是否季节性路段：1 是 */
    private Integer seasonal;

    /** 是否封闭：1 封闭 */
    private Integer closed;

    /** 封闭原因 */
    private String closeReason;

    /** 是否双向：1 是 */
    private Integer bidirectional;

    /** 数据来源说明 */
    private String sourceNote;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFromPoiId() {
        return fromPoiId;
    }

    public void setFromPoiId(Long fromPoiId) {
        this.fromPoiId = fromPoiId;
    }

    public Long getToPoiId() {
        return toPoiId;
    }

    public void setToPoiId(Long toPoiId) {
        this.toPoiId = toPoiId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public Integer getDescentM() {
        return descentM;
    }

    public void setDescentM(Integer descentM) {
        this.descentM = descentM;
    }

    public Integer getDurationMin() {
        return durationMin;
    }

    public void setDurationMin(Integer durationMin) {
        this.durationMin = durationMin;
    }

    public String getSurface() {
        return surface;
    }

    public void setSurface(String surface) {
        this.surface = surface;
    }

    public Integer getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Integer difficulty) {
        this.difficulty = difficulty;
    }

    public Integer getSeasonal() {
        return seasonal;
    }

    public void setSeasonal(Integer seasonal) {
        this.seasonal = seasonal;
    }

    public Integer getClosed() {
        return closed;
    }

    public void setClosed(Integer closed) {
        this.closed = closed;
    }

    public String getCloseReason() {
        return closeReason;
    }

    public void setCloseReason(String closeReason) {
        this.closeReason = closeReason;
    }

    public Integer getBidirectional() {
        return bidirectional;
    }

    public void setBidirectional(Integer bidirectional) {
        this.bidirectional = bidirectional;
    }

    public String getSourceNote() {
        return sourceNote;
    }

    public void setSourceNote(String sourceNote) {
        this.sourceNote = sourceNote;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
