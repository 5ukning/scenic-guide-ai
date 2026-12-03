package com.scenic.guide.modules.route.dto;

import java.util.List;

/**
 * 路线详情 = RouteItem + 站点列表（按 sortOrder 升序），对应 api.yaml RouteDetail。
 */
public class RouteDetail extends RouteItem {

    private List<RouteSpotItem> spots;

    public List<RouteSpotItem> getSpots() {
        return spots;
    }

    public void setSpots(List<RouteSpotItem> spots) {
        this.spots = spots;
    }
}
