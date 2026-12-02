package com.scenic.guide.modules.route.dto;

import java.util.List;

/**
 * 可选兴趣标签响应 data，对应 api.yaml RouteTagsResponse.data。
 */
public class RouteTagsData {

    private List<String> tags;

    public RouteTagsData() {
    }

    public RouteTagsData(List<String> tags) {
        this.tags = tags;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }
}
