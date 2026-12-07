package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 分队上下文（api.yaml SplitContext，F6）：行进页显示"我这一队"与汇合倒计时。
 *
 * <p>只描述本队视角：另一队的实时进度不跨设备暴露，
 * 提醒只能基于约定汇合时刻推，不能假装知道对方走到哪了。</p>
 */
public class SplitContext {

    /** 本队标识 A / B */
    private String groupTag;

    private Long meetPoiId;

    private String meetName;

    /** 约定汇合时刻 */
    private LocalDateTime meetAt;

    /** 距汇合时刻的分钟数；负数表示已过 */
    private Integer minutesToMeet;

    /** 本队是否已经到达汇合节点 */
    private Boolean arrivedAtMeet;

    /** 汇合前 15 分钟起的提醒（双向：两队在各自手机上都会收到） */
    private List<NoticeItem> reminders;

    /** 超时未汇合的等待建议；未超时为 null */
    private String waitingAdvice;

    public String getGroupTag() {
        return groupTag;
    }

    public void setGroupTag(String groupTag) {
        this.groupTag = groupTag;
    }

    public Long getMeetPoiId() {
        return meetPoiId;
    }

    public void setMeetPoiId(Long meetPoiId) {
        this.meetPoiId = meetPoiId;
    }

    public String getMeetName() {
        return meetName;
    }

    public void setMeetName(String meetName) {
        this.meetName = meetName;
    }

    public LocalDateTime getMeetAt() {
        return meetAt;
    }

    public void setMeetAt(LocalDateTime meetAt) {
        this.meetAt = meetAt;
    }

    public Integer getMinutesToMeet() {
        return minutesToMeet;
    }

    public void setMinutesToMeet(Integer minutesToMeet) {
        this.minutesToMeet = minutesToMeet;
    }

    public Boolean getArrivedAtMeet() {
        return arrivedAtMeet;
    }

    public void setArrivedAtMeet(Boolean arrivedAtMeet) {
        this.arrivedAtMeet = arrivedAtMeet;
    }

    public List<NoticeItem> getReminders() {
        return reminders;
    }

    public void setReminders(List<NoticeItem> reminders) {
        this.reminders = reminders;
    }

    public String getWaitingAdvice() {
        return waitingAdvice;
    }

    public void setWaitingAdvice(String waitingAdvice) {
        this.waitingAdvice = waitingAdvice;
    }
}
