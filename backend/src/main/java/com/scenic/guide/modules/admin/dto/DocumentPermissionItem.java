package com.scenic.guide.modules.admin.dto;

import java.time.LocalDateTime;

/**
 * 文档权限规则，对应 api.yaml DocumentPermissionItem。
 */
public class DocumentPermissionItem {

    private Long id;

    private Long documentId;

    private String role;

    /** VIEW=可见 / EDIT=可编辑。 */
    private String permission;

    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getDocumentId() {
        return documentId;
    }

    public void setDocumentId(Long documentId) {
        this.documentId = documentId;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getPermission() {
        return permission;
    }

    public void setPermission(String permission) {
        this.permission = permission;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
