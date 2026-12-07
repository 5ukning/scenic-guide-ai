package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 顶部提示条（api.yaml NoticeItem，F11）：优先级最高的信息，行进页置顶展示。
 *
 * <p>四种来源：封闭、风险（含恶劣天气）、超时未下撤、离线。
 * 后端只给前三类，离线由前端本地生成。</p>
 */
public class NoticeItem {

    /** CLOSURE 封闭 / RISK 风险与天气 / OVERDUE 超时未下撤 / OFFLINE 离线 */
    private String kind;

    /** DANGER / WARN / INFO */
    private String level;

    private String title;

    private String detail;

    /** 相关对象编号，便于前端高亮路线上的节点 */
    private String targetCode;

    /** 下次提醒时刻（超时未下撤每 30 分钟一次）；其它类型为 null */
    private LocalDateTime remindAt;

    private List<NoticeAction> actions;

    /** 提示里的动作按钮。 */
    public static class NoticeAction {

        /** CHANGE 改线 / RESCHEDULE 改期 / HELP 求助 / FINISH 结束 */
        private String action;

        private String label;

        public NoticeAction() {
        }

        public NoticeAction(String action, String label) {
            this.action = action;
            this.label = label;
        }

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
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public String getTargetCode() {
        return targetCode;
    }

    public void setTargetCode(String targetCode) {
        this.targetCode = targetCode;
    }

    public LocalDateTime getRemindAt() {
        return remindAt;
    }

    public void setRemindAt(LocalDateTime remindAt) {
        this.remindAt = remindAt;
    }

    public List<NoticeAction> getActions() {
        return actions;
    }

    public void setActions(List<NoticeAction> actions) {
        this.actions = actions;
    }
}
