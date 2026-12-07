package com.scenic.guide.modules.guide.dto;

/**
 * 决策卡里的一个选项（api.yaml DecisionCard.options）。
 */
public class DecisionOption {

    /** 动作：CONTINUE 继续 / BACK 折返 / CHANGE 换线 */
    private String action;

    /** 选项文案 */
    private String label;

    /** 该选项后续里程（米） */
    private Integer distanceM;

    /** 该选项预计耗时（分钟） */
    private Integer durationMin;

    /** 放弃内容 */
    private String giveUp;

    /** CHANGE 选项的目标节点 ID */
    private Long targetId;

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public Integer getDistanceM() {
        return distanceM;
    }

    public void setDistanceM(Integer distanceM) {
        this.distanceM = distanceM;
    }

    public Integer getDurationMin() {
        return durationMin;
    }

    public void setDurationMin(Integer durationMin) {
        this.durationMin = durationMin;
    }

    public String getGiveUp() {
        return giveUp;
    }

    public void setGiveUp(String giveUp) {
        this.giveUp = giveUp;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }
}
