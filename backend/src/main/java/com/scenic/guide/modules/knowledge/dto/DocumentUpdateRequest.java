package com.scenic.guide.modules.knowledge.dto;

/**
 * 编辑文档元信息请求，对应 api.yaml DocumentUpdateRequest。
 *
 * <p>仅修改标题、分类、状态等元信息，不重建切片。
 * status 合法流转：PENDING→READY / PENDING→FAILED / FAILED→PENDING / READY→READY（保持）；
 * 新旧状态相同视为保持，同样允许。</p>
 */
public class DocumentUpdateRequest {

    private String title;

    private String category;

    private String status;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
