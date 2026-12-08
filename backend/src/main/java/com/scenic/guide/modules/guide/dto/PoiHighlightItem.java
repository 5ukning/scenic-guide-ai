package com.scenic.guide.modules.guide.dto;

import java.math.BigDecimal;

/**
 * 首页「必看」节点摘要（T-V2-29）。
 *
 * <p>首页是内容展示页，先让人看有什么、值不值得来，再谈怎么走。这里只给列表卡需要的字段，
 * 三档讲解全文仍由 {@code GET /api/poi/{id}/notes} 按需拉，避免首页一次拖 149 条正文。</p>
 */
public class PoiHighlightItem {

    /** 节点 ID（前端跳 /spot/{id}） */
    private Long id;

    /** 节点编号 */
    private String nodeCode;

    /** 节点名称 */
    private String name;

    /** 类型：山峰 / 观景 / 水景 / 枢纽… */
    private String type;

    /** 一句话档（≤30 字）；资料未收录时为 null，前端只显示名称与类型 */
    private String noteLine;

    /** 海拔（米）；梧桐山有 43 个节点无高程，允许为 null */
    private BigDecimal elevM;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNodeCode() {
        return nodeCode;
    }

    public void setNodeCode(String nodeCode) {
        this.nodeCode = nodeCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getNoteLine() {
        return noteLine;
    }

    public void setNoteLine(String noteLine) {
        this.noteLine = noteLine;
    }

    public BigDecimal getElevM() {
        return elevM;
    }

    public void setElevM(BigDecimal elevM) {
        this.elevM = elevM;
    }
}
