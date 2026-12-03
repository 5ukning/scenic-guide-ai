package com.scenic.guide.modules.route.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * 新增/编辑路线请求，对应 api.yaml RouteSaveRequest。
 * spots 传入则全量替换原有站点，不传则保留原站点。
 */
public class RouteSaveRequest {

    @NotBlank(message = "路线名称不能为空")
    private String name;

    private String description;

    /** 兴趣标签，英文逗号分隔字符串。 */
    private String tags;

    /** ENABLED / DISABLED；缺省 ENABLED。 */
    private String status;

    private List<RouteSpotItem> spots;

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

    public List<RouteSpotItem> getSpots() {
        return spots;
    }

    public void setSpots(List<RouteSpotItem> spots) {
        this.spots = spots;
    }
}
