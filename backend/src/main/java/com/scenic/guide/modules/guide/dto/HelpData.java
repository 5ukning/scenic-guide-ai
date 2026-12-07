package com.scenic.guide.modules.guide.dto;

/**
 * 求助信息（api.yaml HelpData，F12）。
 *
 * <p>只给电话与最近下撤点，**不做定位推断**，也不给 AED 位置——
 * 这些信息现场公告比系统准。</p>
 */
public class HelpData {

    /** 景区救援电话 */
    private String hotline;

    /** 报警电话 */
    private String police;

    /** 最近下撤点；没有行程或没有进度时为 null */
    private HelpExit nearestExit;

    /** 兜底提示 */
    private String note;

    public String getHotline() {
        return hotline;
    }

    public void setHotline(String hotline) {
        this.hotline = hotline;
    }

    public String getPolice() {
        return police;
    }

    public void setPolice(String police) {
        this.police = police;
    }

    public HelpExit getNearestExit() {
        return nearestExit;
    }

    public void setNearestExit(HelpExit nearestExit) {
        this.nearestExit = nearestExit;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
