package com.scenic.guide.modules.guide.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 路段维护请求，对应 api.yaml EdgeSaveRequest。
 *
 * <p>from_poi_id + to_poi_id 唯一；bidirectional=1 时图装配建双向边，
 * 写库只存一条（同段可被多条路线复用）。</p>
 */
public class EdgeSaveRequest {

    @NotNull(message = "起点不能为空")
    private Long fromPoiId;

    @NotNull(message = "终点不能为空")
    private Long toPoiId;

    @Size(max = 64, message = "路段名称最长 64 字")
    private String name;

    @NotNull(message = "里程不能为空")
    @Min(value = 1, message = "里程至少 1 米")
    private Integer distanceM;

    @Min(value = 0, message = "爬升不能为负")
    private Integer ascentM;

    @Min(value = 0, message = "下降不能为负")
    private Integer descentM;

    @NotNull(message = "耗时不能为空")
    @Min(value = 1, message = "耗时至少 1 分钟")
    private Integer durationMin;

    /** PAVED / STEP / DIRT / MIXED；未传按 MIXED。 */
    private String surface;

    @Min(value = 1, message = "难度 1–5")
    @Max(value = 5, message = "难度 1–5")
    private Integer difficulty;

    private Boolean seasonal;

    private Boolean closed;

    @Size(max = 128, message = "封闭原因最长 128 字")
    private String closeReason;

    private Boolean bidirectional;

    @NotBlank(message = "来源说明不能为空")
    @Size(max = 255)
    private String sourceNote;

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
