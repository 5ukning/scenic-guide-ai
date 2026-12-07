package com.scenic.guide.modules.guide.dto;

/**
 * 成绩单四数字（api.yaml SummaryStat）。
 */
public class SummaryStat {

    /** 总里程（米） */
    private Integer totalDistanceM;

    /** 累计爬升（米） */
    private Integer totalAscentM;

    /** 总用时（秒） */
    private Integer totalElapsedS;

    /** 步数（约） */
    private Integer steps;

    /** 步数口径：ESTIMATE/SENSOR/WECHAT */
    private String stepsSource;

    public Integer getTotalDistanceM() {
        return totalDistanceM;
    }

    public void setTotalDistanceM(Integer totalDistanceM) {
        this.totalDistanceM = totalDistanceM;
    }

    public Integer getTotalAscentM() {
        return totalAscentM;
    }

    public void setTotalAscentM(Integer totalAscentM) {
        this.totalAscentM = totalAscentM;
    }

    public Integer getTotalElapsedS() {
        return totalElapsedS;
    }

    public void setTotalElapsedS(Integer totalElapsedS) {
        this.totalElapsedS = totalElapsedS;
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
}
