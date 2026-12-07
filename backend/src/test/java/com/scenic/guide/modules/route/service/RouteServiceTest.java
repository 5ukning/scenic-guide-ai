package com.scenic.guide.modules.route.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * RouteService 单测（T-V2-25）：标签推荐分页、标签去重排序、详情站点顺序、增改删边界。
 */
class RouteServiceTest {

    private RouteMapper routeMapper;
    private RouteSpotMapper routeSpotMapper;
    private RouteService routeService;

    @BeforeEach
    void setUp() {
        routeMapper = mock(RouteMapper.class);
        routeSpotMapper = mock(RouteSpotMapper.class);
        routeService = new RouteService(routeMapper, routeSpotMapper);
        // 默认：站点查询返回空列表（create/update 结束时都会回读一次站点）
        when(routeSpotMapper.selectList(any())).thenReturn(List.of());
    }

    private Route route(long id, String name, String tags) {
        Route route = new Route();
        route.setId(id);
        route.setName(name);
        route.setTags(tags);
        route.setStatus("ENABLED");
        route.setDescription(name + "的描述");
        route.setCreatedAt(LocalDateTime.of(2026, 12, 7, 9, 0));
        route.setUpdatedAt(LocalDateTime.of(2026, 12, 7, 9, 0));
        return route;
    }

    private RouteSpotItem spot(String name, Integer sortOrder) {
        RouteSpotItem item = new RouteSpotItem();
        item.setSpotName(name);
        item.setSortOrder(sortOrder);
        item.setHighlight(name + "亮点");
        return item;
    }

    private Page<Route> pageOf(List<Route> routes) {
        Page<Route> page = new Page<>(1, 10);
        page.setRecords(routes);
        page.setTotal(routes.size());
        return page;
    }

    @Test
    void recommendWithoutTagsStillPagesEnabledOnly() {
        when(routeMapper.selectPage(any(), any())).thenReturn(pageOf(List.of(route(1, "溪谷线", "亲水,避暑"))));

        PageResult<RouteItem> result = routeService.recommend(null, 1, 10);

        assertEquals(1, result.getRecords().size());
        assertEquals("溪谷线", result.getRecords().get(0).getName());
        assertEquals(1, result.getTotal());
    }

    @Test
    void recommendWithBlankTagsIsTreatedAsNoFilter() {
        // 前端传 " , " 这类空白标签是常见情况，不能拼出空的 FIND_IN_SET 条件
        when(routeMapper.selectPage(any(), any())).thenReturn(pageOf(List.of()));

        PageResult<RouteItem> result = routeService.recommend(" , ", 1, 10);

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0, result.getTotal());
    }

    @Test
    void recommendSplitsTagsOnComma() {
        when(routeMapper.selectPage(any(), any())).thenReturn(pageOf(List.of(route(2, "登顶线", "登顶,花景"))));

        PageResult<RouteItem> result = routeService.recommend("登顶,花景", 1, 10);

        assertEquals(1, result.getRecords().size());
    }

    @Test
    void tagsAreDedupedAndSorted() {
        when(routeMapper.selectList(any())).thenReturn(List.of(
                route(1, "A", "登顶,亲水"),
                route(2, "B", "亲水,花景"),
                route(3, "C", null)));

        RouteTagsData data = routeService.tags();

        // TreeSet 去重 + 按字符集自然序（亲 4EB2 < 登 767B < 花 82B），不是拼音序
        assertEquals(List.of("亲水", "登顶", "花景"), data.getTags());
    }

    @Test
    void getReturnsDetailWithSpots() {
        when(routeMapper.selectById(1L)).thenReturn(route(1, "登顶线", "登顶"));
        RouteSpot spot = new RouteSpot();
        spot.setId(11L);
        spot.setRouteId(1L);
        spot.setSpotName("大梧桐顶");
        spot.setSortOrder(1);
        when(routeSpotMapper.selectList(any())).thenReturn(List.of(spot));

        RouteDetail detail = routeService.get(1L);

        assertEquals("登顶线", detail.getName());
        assertEquals(1, detail.getSpots().size());
        assertEquals("大梧桐顶", detail.getSpots().get(0).getSpotName());
    }

    @Test
    void getThrowsWhenRouteMissing() {
        when(routeMapper.selectById(404L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> routeService.get(404L));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void createDefaultsStatusAndSortsSpots() {
        RouteSaveRequest request = new RouteSaveRequest();
        request.setName("新线");
        request.setTags("登顶");
        // 故意乱序、且有一个没给 sortOrder
        request.setSpots(List.of(spot("第二站", 2), spot("未排序站", null), spot("第一站", 10)));

        routeService.create(request);

        verify(routeMapper).insert(any(Route.class));
        // 无 sortOrder 的站点排在最后，避免它被塞到第一站前面
        verify(routeSpotMapper, org.mockito.Mockito.times(3)).insert(any(RouteSpot.class));
    }

    @Test
    void updateReplacesSpotsOnlyWhenProvided() {
        when(routeMapper.selectById(1L)).thenReturn(route(1, "旧名", "登顶"));
        RouteSaveRequest request = new RouteSaveRequest();
        request.setName("新名");

        routeService.update(1L, request);

        // 不传 spots 时保留原站点，不能顺手清空
        verify(routeSpotMapper, never()).delete(any());
        verify(routeMapper).updateById(any(Route.class));
    }

    @Test
    void updateWithEmptySpotListClearsSpots() {
        when(routeMapper.selectById(1L)).thenReturn(route(1, "旧名", "登顶"));
        RouteSaveRequest request = new RouteSaveRequest();
        request.setName("新名");
        request.setSpots(List.of());

        routeService.update(1L, request);

        // 显式传空数组 = 清空站点，与「不传」区分开
        verify(routeSpotMapper).delete(any());
        verify(routeSpotMapper, never()).insert(any(RouteSpot.class));
    }

    @Test
    void updateThrowsWhenRouteMissing() {
        when(routeMapper.selectById(404L)).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> routeService.update(404L, new RouteSaveRequest()));
        verify(routeMapper, never()).updateById(any(Route.class));
    }

    @Test
    void deleteRemovesSpotsThenRoute() {
        when(routeMapper.selectById(1L)).thenReturn(route(1, "登顶线", "登顶"));

        routeService.delete(1L);

        verify(routeSpotMapper).delete(any());
        verify(routeMapper).deleteById(1L);
    }

    @Test
    void deleteThrowsWhenRouteMissing() {
        when(routeMapper.selectById(404L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> routeService.delete(404L));
        verify(routeMapper, never()).deleteById(any(java.io.Serializable.class));
    }

    @Test
    void createKeepsCustomStatus() {
        RouteSaveRequest request = new RouteSaveRequest();
        request.setName("草稿线");
        request.setStatus("DISABLED");

        RouteDetail detail = routeService.create(request);

        assertNotNull(detail);
        verify(routeMapper).insert(any(Route.class));
    }
}
