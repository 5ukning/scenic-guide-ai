package com.scenic.guide.modules.guide.dto;

/**
 * 行进页可用操作（api.yaml GuidanceData.actions）。
 */
public class GuidanceAction {

    /** 操作标识：CHECKIN/CHANGE/DECISION/SPLIT/FINISH/HELP */
    private String action;

    /** 按钮文案 */
    private String label;

    /** 是否可点 */
    private Boolean enabled;

    /** 不可点原因 */
    private String reason;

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

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
