package com.scenic.guide.modules.admin.dto;

import java.util.List;

/**
 * 文档权限列表 data，对应 api.yaml DocumentPermissionListResponse.data。
 */
public class DocumentPermissionListData {

    private List<DocumentPermissionItem> records;

    public DocumentPermissionListData() {
    }

    public DocumentPermissionListData(List<DocumentPermissionItem> records) {
        this.records = records;
    }

    public List<DocumentPermissionItem> getRecords() {
        return records;
    }

    public void setRecords(List<DocumentPermissionItem> records) {
        this.records = records;
    }
}
