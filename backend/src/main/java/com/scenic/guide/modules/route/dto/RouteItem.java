package com.scenic.guide.modules.route.dto;

/**
 * 路线摘要，对应 api.yaml RouteItem。
 */
public class RouteItem {

    private Long id;

    private String name;

    private String description;

    /** 兴趣标签，英文逗号分隔字符串。 */
    private String tags;

    private String status;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTags() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
