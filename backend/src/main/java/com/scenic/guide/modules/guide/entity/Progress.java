package com.scenic.guide.modules.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;
/**
 * 行进进度，对应 progress 表（一 plan 一行）。
 */
@TableName("progress")
public class Progress {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属行程 */
    private Long tripId;

    /** 对应计划 */
    private Long planId;

    /** 当前所在节点 */
    private Long currentPoiId;

    /** 已到达节点编号，逗号分隔 */
    private String checkedCodes;

    /** 已走里程（米） */
    private Integer walkedM;

    /** 已用时（秒） */
    private Integer elapsedS;

    /** 步数 */
    private Integer steps;

    /** 步数基数 */
    private Integer baseSteps;

    /** 步数口径：ESTIMATE/SENSOR/WECHAT */
    private String stepsSource;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTripId() {
        return tripId;
    }

    public void setTripId(Long tripId) {
        this.tripId = tripId;
    }

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public Long getCurrentPoiId() {
        return currentPoiId;
    }

    public void setCurrentPoiId(Long currentPoiId) {
        this.currentPoiId = currentPoiId;
    }

    public String getCheckedCodes() {
        return checkedCodes;
    }

    public void setCheckedCodes(String checkedCodes) {
        this.checkedCodes = checkedCodes;
    }

    public Integer getWalkedM() {
        return walkedM;
    }

    public void setWalkedM(Integer walkedM) {
        this.walkedM = walkedM;
    }

    public Integer getElapsedS() {
        return elapsedS;
    }

    public void setElapsedS(Integer elapsedS) {
        this.elapsedS = elapsedS;
    }

    public Integer getSteps() {
        return steps;
    }

    public void setSteps(Integer steps) {
        this.steps = steps;
    }

    public Integer getBaseSteps() {
        return baseSteps;
    }

    public void setBaseSteps(Integer baseSteps) {
        this.baseSteps = baseSteps;
    }

    public String getStepsSource() {
        return stepsSource;
    }

    public void setStepsSource(String stepsSource) {
        this.stepsSource = stepsSource;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
