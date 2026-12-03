package com.scenic.guide.modules.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 按文档批量维护权限请求，对应 api.yaml DocumentPermissionUpdateRequest。
 * 语义：全量替换该文档的权限规则。
 */
public class DocumentPermissionUpdateRequest {

    @NotNull(message = "文档 ID 不能为空")
    private Long documentId;

    @NotEmpty(message = "权限规则列表不能为空")
    private List<PermissionRule> permissions;

    public Long getDocumentId() {
        return documentId;
    }

    public void setDocumentId(Long documentId) {
        this.documentId = documentId;
    }

    public List<PermissionRule> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<PermissionRule> permissions) {
        this.permissions = permissions;
    }

    /** 单条权限规则。 */
    public static class PermissionRule {

        @NotBlank(message = "角色标识不能为空")
        private String role;

        @NotBlank(message = "权限类型不能为空")
        private String permission;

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
    }
}
