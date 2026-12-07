package com.scenic.guide.modules.guide.service;

import com.scenic.guide.modules.guide.dto.HelpData;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Progress;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.PlanMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.ProgressMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * HelpService 单测：只给电话与下撤点、不推断位置。
 */
class HelpServiceTest {

    private PoiMapper poiMapper;
    private ProgressMapper progressMapper;
    private PlanMapper planMapper;
    private GraphService graphService;
    private TripService tripService;
    private HelpService helpService;

    @BeforeEach
    void setUp() {
        poiMapper = mock(PoiMapper.class);
        progressMapper = mock(ProgressMapper.class);
        planMapper = mock(PlanMapper.class);
        graphService = mock(GraphService.class);
        tripService = mock(TripService.class);
        helpService = new HelpService(poiMapper, progressMapper, planMapper, graphService, tripService);
        when(graphService.returnDurationMin(any()))
                .thenAnswer(invocation -> {
                    GraphService.Path path = invocation.getArgument(0);
                    return (int) Math.round(path.durationMin() * 0.85);
                });
    }

    private Poi poi(Long id, String code, String name, String type) {
        Poi poi = new Poi();
        poi.setId(id);
        poi.setNodeCode(code);
        poi.setName(name);
        poi.setType(type);
        return poi;
    }

    private Trip trip() {
        Trip trip = new Trip();
        trip.setId(9L);
        trip.setVisitorId(1L);
        trip.setEntryPoiId(1L);
        trip.setState("ACTIVE");
        return trip;
    }

    private Plan plan(Long id) {
        Plan plan = new Plan();
        plan.setId(id);
        plan.setTripId(9L);
        plan.setStatus("ACTIVE");
        return plan;
    }

    private void givenProgressAt(Long poiId) {
        Progress progress = new Progress();
        progress.setTripId(9L);
        progress.setPlanId(50L);
        progress.setCurrentPoiId(poiId);
        when(progressMapper.selectOne(any())).thenReturn(progress);
    }

    @Test
    void helpWithoutTripReturnsPhonesOnly() {
        HelpData data = helpService.help(null, null);

        assertEquals("0755-25708918", data.getHotline());
        assertEquals("110", data.getPolice());
        assertNull(data.getNearestExit());
        assertTrue(data.getNote().contains("不推断"));
    }

    @Test
    void helpWithoutProgressDegradesToPhones() {
        when(tripService.activePlan(9L)).thenReturn(plan(50L));
        when(progressMapper.selectOne(any())).thenReturn(null);

        HelpData data = helpService.help(trip(), null);

        assertEquals("0755-25708918", data.getHotline());
        assertNull(data.getNearestExit());
    }

    @Test
    void nearestExitPicksShortestDownhill() {
        when(tripService.activePlan(9L)).thenReturn(plan(50L));
        givenProgressAt(5L);

        Poi near = poi(1L, "E1", "北大门牌坊", "入口");
        Poi far = poi(2L, "E2", "南大门主入口", "入口");
        when(poiMapper.selectList(any())).thenReturn(List.of(near, far));
        when(graphService.pois()).thenReturn(Map.of(1L, near, 2L, far, 5L, poi(5L, "H3", "好汉坡广场", "枢纽")));

        // 到 E1：一条边 1200m / 40 分钟；到 E2：两条边 2000m / 100 分钟
        GraphService.Path toE1 = new GraphService.Path(List.of(
                new GraphService.Arc(31L, 5L, 1L, 1200, 0, 40, "STEP", 3)), 1200, 0, 40);
        GraphService.Path toE2 = new GraphService.Path(List.of(
                new GraphService.Arc(32L, 5L, 6L, 900, 20, 45, "STEP", 3),
                new GraphService.Arc(33L, 6L, 2L, 1100, 0, 55, "PAVED", 2)), 2000, 20, 100);
        when(graphService.shortestPath(eq(5L), eq(1L))).thenReturn(Optional.of(toE1));
        when(graphService.shortestPath(eq(5L), eq(2L))).thenReturn(Optional.of(toE2));

        HelpData data = helpService.help(trip(), null);
        assertNotNull(data.getNearestExit());
        // 40 * 0.85 = 34 分钟，比 100 * 0.85 = 85 分钟近
        assertEquals("E1", data.getNearestExit().getNodeCode());
        assertEquals(34, data.getNearestExit().getDurationMin());
        assertEquals(1200, data.getNearestExit().getDistanceM());
        assertTrue(data.getNearestExit().getDirection().contains("沿原路折返"));
    }

    @Test
    void unreachableExitsYieldNoNearestExit() {
        when(tripService.activePlan(9L)).thenReturn(plan(50L));
        givenProgressAt(5L);
        when(poiMapper.selectList(any())).thenReturn(List.of(poi(1L, "E1", "北大门牌坊", "入口")));
        when(graphService.shortestPath(anyLong(), anyLong())).thenReturn(Optional.empty());

        HelpData data = helpService.help(trip(), null);

        assertNull(data.getNearestExit());
        assertEquals("110", data.getPolice());
    }

    @Test
    void foreignPlanIdDegradesInsteadOfThrowing() {
        when(planMapper.selectById(77L)).thenReturn(null);

        HelpData data = helpService.help(trip(), 77L);

        assertNull(data.getNearestExit());
        assertEquals("0755-25708918", data.getHotline());
    }
}
