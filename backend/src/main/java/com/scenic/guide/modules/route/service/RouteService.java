package com.scenic.guide.modules.route.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.common.PageResult;
import com.scenic.guide.modules.route.dto.RouteDetail;
import com.scenic.guide.modules.route.dto.RouteItem;
import com.scenic.guide.modules.route.dto.RouteSaveRequest;
import com.scenic.guide.modules.route.dto.RouteSpotItem;
import com.scenic.guide.modules.route.dto.RouteTagsData;
import com.scenic.guide.modules.route.entity.Route;
import com.scenic.guide.modules.route.entity.RouteSpot;
import com.scenic.guide.modules.route.mapper.RouteMapper;
import com.scenic.guide.modules.route.mapper.RouteSpotMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 路线业务逻辑（M3）：标签推荐（仅 ENABLED、OR 精确匹配）、标签汇总、
 * 详情（站点按 sortOrder 升序）、增删改（供 M5 后台调用）。
 */
@Service
public class RouteService {

    private final RouteMapper routeMapper;
    private final RouteSpotMapper routeSpotMapper;

    public RouteService(RouteMapper routeMapper, RouteSpotMapper routeSpotMapper) {
        this.routeMapper = routeMapper;
        this.routeSpotMapper = routeSpotMapper;
    }

    /** 按兴趣标签推荐路线：仅 ENABLED；tags 逗号分隔，OR 精确匹配。 */
    public PageResult<RouteItem> recommend(String tags, int current, int size) {
        LambdaQueryWrapper<Route> wrapper = new LambdaQueryWrapper<Route>()
                .eq(Route::getStatus, "ENABLED");
        List<String> tagList = splitTags(tags);
        if (!tagList.isEmpty()) {
            wrapper.and(w -> {
                for (int i = 0; i < tagList.size(); i++) {
                    if (i > 0) {
                        w.or();
                    }
                    // 标签存英文逗号分隔值，FIND_IN_SET 为单标签精确匹配
                    w.apply("FIND_IN_SET({0}, tags)", tagList.get(i).strip());
                }
            });
        }
        Page<Route> page = routeMapper.selectPage(new Page<>(current, size),
                wrapper.orderByAsc(Route::getId));
        List<RouteItem> records = page.getRecords().stream().map(this::toItem).toList();
        return PageResult.of(records, page.getTotal(), current, size);
    }

    /** 汇总 ENABLED 路线的可选标签，去重排序。 */
    public RouteTagsData tags() {
        List<Route> routes = routeMapper.selectList(
                new LambdaQueryWrapper<Route>().eq(Route::getStatus, "ENABLED"));
        Set<String> tags = new TreeSet<>();
        for (Route route : routes) {
            tags.addAll(splitTags(route.getTags()));
        }
        return new RouteTagsData(new ArrayList<>(tags));
    }

    /** 路线详情，站点按 sortOrder 升序。 */
    public RouteDetail get(Long id) {
        Route route = requireRoute(id);
        return toDetail(route);
    }

    /** 新增路线，随路线一并写入站点。 */
    @Transactional
    public RouteDetail create(RouteSaveRequest request) {
        LocalDateTime now = LocalDateTime.now();
        Route route = new Route();
        route.setName(request.getName());
        route.setDescription(request.getDescription());
        route.setTags(request.getTags());
        route.setStatus(resolveStatus(request.getStatus()));
        route.setCreatedAt(now);
        route.setUpdatedAt(now);
        routeMapper.insert(route);
        insertSpots(route.getId(), request.getSpots(), now);
        return toDetail(route);
    }

    /** 编辑路线；spots 传入则全量替换，不传保留原站点。 */
    @Transactional
    public RouteDetail update(Long id, RouteSaveRequest request) {
        Route route = requireRoute(id);
        route.setName(request.getName());
        if (request.getDescription() != null) {
            route.setDescription(request.getDescription());
        }
        if (request.getTags() != null) {
            route.setTags(request.getTags());
        }
        route.setStatus(resolveStatus(request.getStatus()));
        route.setUpdatedAt(LocalDateTime.now());
        routeMapper.updateById(route);
        if (request.getSpots() != null) {
            routeSpotMapper.delete(
                    new LambdaQueryWrapper<RouteSpot>().eq(RouteSpot::getRouteId, id));
            insertSpots(id, request.getSpots(), LocalDateTime.now());
        }
        return toDetail(routeMapper.selectById(id));
    }

    /** 删除路线及其站点。 */
    @Transactional
    public void delete(Long id) {
        requireRoute(id);
        routeSpotMapper.delete(new LambdaQueryWrapper<RouteSpot>().eq(RouteSpot::getRouteId, id));
        routeMapper.deleteById(id);
    }

    // ---------- 内部逻辑 ----------

    private void insertSpots(Long routeId, List<RouteSpotItem> spots, LocalDateTime now) {
        if (spots == null || spots.isEmpty()) {
            return;
        }
        List<RouteSpotItem> sorted = new ArrayList<>(spots);
        sorted.sort(Comparator.comparing(s -> s.getSortOrder() == null ? Integer.MAX_VALUE : s.getSortOrder()));
        for (int i = 0; i < sorted.size(); i++) {
            RouteSpotItem item = sorted.get(i);
            RouteSpot spot = new RouteSpot();
            spot.setRouteId(routeId);
            spot.setSpotName(item.getSpotName());
            spot.setSortOrder(item.getSortOrder() == null ? i : item.getSortOrder());
            spot.setHighlight(item.getHighlight());
            spot.setSourceRef(item.getSourceRef());
            spot.setCreatedAt(now);
            routeSpotMapper.insert(spot);
        }
    }

    private String resolveStatus(String status) {
        return StringUtils.hasText(status) ? status : "ENABLED";
    }

    private List<String> splitTags(String tags) {
        if (!StringUtils.hasText(tags)) {
            return List.of();
        }
        return java.util.Arrays.stream(tags.split(","))
                .map(String::strip)
                .filter(StringUtils::hasText)
                .distinct()
                .collect(Collectors.toList());
    }

    private Route requireRoute(Long id) {
        Route route = routeMapper.selectById(id);
        if (route == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "路线不存在");
        }
        return route;
    }

    private RouteItem toItem(Route route) {
        RouteItem item = new RouteItem();
        fillItem(item, route);
        return item;
    }

    private RouteDetail toDetail(Route route) {
        RouteDetail detail = new RouteDetail();
        fillItem(detail, route);
        List<RouteSpotItem> spots = routeSpotMapper.selectList(
                        new LambdaQueryWrapper<RouteSpot>()
                                .eq(RouteSpot::getRouteId, route.getId())
                                .orderByAsc(RouteSpot::getSortOrder))
                .stream().map(this::toSpotItem).toList();
        detail.setSpots(spots);
        return detail;
    }

    private void fillItem(RouteItem item, Route route) {
        item.setId(route.getId());
        item.setName(route.getName());
        item.setDescription(route.getDescription());
        item.setTags(route.getTags());
        item.setStatus(route.getStatus());
    }

    private RouteSpotItem toSpotItem(RouteSpot spot) {
        RouteSpotItem item = new RouteSpotItem();
        item.setId(spot.getId());
        item.setSpotName(spot.getSpotName());
        item.setSortOrder(spot.getSortOrder());
        item.setHighlight(spot.getHighlight());
        item.setSourceRef(spot.getSourceRef());
        return item;
    }
}
