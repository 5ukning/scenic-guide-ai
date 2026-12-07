package com.scenic.guide.modules.guide.dto;

import java.math.BigDecimal;

/**
 * 行进主屏顶部数据条（api.yaml DataBar），步数一律标约并带口径。
 */
public class DataBar {

    /** 已走里程（米），单调不减 */
    private Integer walkedM;

    /** 已用时（秒） */
    private Integer elapsedS;

    /** 步数（已扣除 base_steps） */
    private Integer steps;

    /** 步数口径：ESTIMATE/SENSOR/WECHAT */
    private String stepsSource;

    /** 是否为约数；ESTIMATE 恒为 true */
    private Boolean approx;

    /** 当前海拔（米），未知为 null */
    private BigDecimal currentElevM;

    /** 累计爬升（米） */
    private Integer totalAscentM;

    /** 剩余里程（米） */
    private Integer remainingM;

    /** 剩余耗时（分钟） */
    private Integer remainingMin;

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

    public String getStepsSource() {
        return stepsSource;
    }

    public void setStepsSource(String stepsSource) {
        this.stepsSource = stepsSource;
    }

    public Boolean getApprox() {
        return approx;
    }

    public void setApprox(Boolean approx) {
        this.approx = approx;
    }

    public BigDecimal getCurrentElevM() {
        return currentElevM;
    }

    public void setCurrentElevM(BigDecimal currentElevM) {
        this.currentElevM = currentElevM;
    }

    public Integer getTotalAscentM() {
        return totalAscentM;
    }

    public void setTotalAscentM(Integer totalAscentM) {
        this.totalAscentM = totalAscentM;
    }

    public Integer getRemainingM() {
        return remainingM;
    }

    public void setRemainingM(Integer remainingM) {
        this.remainingM = remainingM;
    }

    public Integer getRemainingMin() {
        return remainingMin;
    }

    public void setRemainingMin(Integer remainingMin) {
        this.remainingMin = remainingMin;
    }
}
