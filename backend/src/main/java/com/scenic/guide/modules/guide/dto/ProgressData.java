package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 进度推进 / 校正返回体（api.yaml ProgressData）。
 */
public class ProgressData {

    /** 计划 ID */
    private Long planId;

    /** 当前节点 ID */
    private Long currentPoiId;

    /** 当前节点编号 */
    private String currentNodeCode;

    /** 当前节点名称 */
    private String currentNodeName;

    /** 已到达节点编号 */
    private List<String> checkedCodes;

    /** 已走里程（米） */
    private Integer walkedM;

    /** 已用时（秒） */
    private Integer elapsedS;

    /** 步数 */
    private Integer steps;

    /** 步数口径 */
    private String stepsSource;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    /** 节点卡；仅 checkin 返回，校正时为 null */
    private NodeCard nodeCard;

    /** 决策卡；打卡落到枢纽白名单且决策次数未满 3 次时返回 */
    private DecisionCard decisionCard;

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

    public String getCurrentNodeCode() {
        return currentNodeCode;
    }

    public void setCurrentNodeCode(String currentNodeCode) {
        this.currentNodeCode = currentNodeCode;
    }

    public String getCurrentNodeName() {
        return currentNodeName;
    }

    public void setCurrentNodeName(String currentNodeName) {
        this.currentNodeName = currentNodeName;
    }

    public List<String> getCheckedCodes() {
        return checkedCodes;
    }

    public void setCheckedCodes(List<String> checkedCodes) {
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

    public NodeCard getNodeCard() {
        return nodeCard;
    }

    public void setNodeCard(NodeCard nodeCard) {
        this.nodeCard = nodeCard;
    }

    public DecisionCard getDecisionCard() {
        return decisionCard;
    }

    public void setDecisionCard(DecisionCard decisionCard) {
        this.decisionCard = decisionCard;
    }
}
