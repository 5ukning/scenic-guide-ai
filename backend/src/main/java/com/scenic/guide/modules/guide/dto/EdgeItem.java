package com.scenic.guide.modules.guide.dto;

/**
 * 路段（api.yaml EdgeItem）。
 */
public class EdgeItem {

    /** 主键 */
    private Long id;

    /** 起点节点 ID */
    private Long fromPoiId;

    /** 起点节点编号 */
    private String fromCode;

    /** 起点节点名称 */
    private String fromName;

    /** 终点节点 ID */
    private Long toPoiId;

    /** 终点节点编号 */
    private String toCode;

    /** 终点节点名称 */
    private String toName;

    /** 路段名称 */
    private String name;

    /** 分段里程（米） */
    private Integer distanceM;

    /** 分段爬升（米） */
    private Integer ascentM;

    /** 分段下降（米） */
    private Integer descentM;

    /** 分段耗时（分钟） */
    private Integer durationMin;

    /** 路面 */
    private String surface;

    /** 难度 1-5 */
    private Integer difficulty;

    /** 是否季节性 */
    private Boolean seasonal;

    /** 是否封闭 */
    private Boolean closed;

    /** 封闭原因 */
    private String closeReason;

    /** 是否双向 */
    private Boolean bidirectional;

    /** 来源说明 */
    private String sourceNote;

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

    public String getFromCode() {
        return fromCode;
    }

    public void setFromCode(String fromCode) {
        this.fromCode = fromCode;
    }

    public String getFromName() {
        return fromName;
    }

    public void setFromName(String fromName) {
        this.fromName = fromName;
    }

    public Long getToPoiId() {
        return toPoiId;
    }

    public void setToPoiId(Long toPoiId) {
        this.toPoiId = toPoiId;
    }

    public String getToCode() {
        return toCode;
    }

    public void setToCode(String toCode) {
        this.toCode = toCode;
    }

    public String getToName() {
        return toName;
    }

    public void setToName(String toName) {
        this.toName = toName;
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

    public Boolean getSeasonal() {
        return seasonal;
    }

    public void setSeasonal(Boolean seasonal) {
        this.seasonal = seasonal;
    }

    public Boolean getClosed() {
        return closed;
    }

    public void setClosed(Boolean closed) {
        this.closed = closed;
    }

    public String getCloseReason() {
        return closeReason;
    }

    public void setCloseReason(String closeReason) {
        this.closeReason = closeReason;
    }

    public Boolean getBidirectional() {
        return bidirectional;
    }

    public void setBidirectional(Boolean bidirectional) {
        this.bidirectional = bidirectional;
    }

    public String getSourceNote() {
        return sourceNote;
    }

    public void setSourceNote(String sourceNote) {
        this.sourceNote = sourceNote;
    }
}
