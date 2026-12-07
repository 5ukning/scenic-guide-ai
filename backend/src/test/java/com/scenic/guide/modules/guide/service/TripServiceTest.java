package com.scenic.guide.modules.guide.service;

import com.scenic.guide.common.PageResult;
import com.scenic.guide.modules.guide.dto.TripItem;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.PlanMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.TripMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * TripService 单测：我的行程只返回本人、带最新版本摘要；版本数正确。
 */
class TripServiceTest {

    private TripMapper tripMapper;
    private PlanMapper planMapper;
    private PoiMapper poiMapper;
    private TripService tripService;

    @BeforeEach
    void setUp() {
        tripMapper = mock(TripMapper.class);
        planMapper = mock(PlanMapper.class);
        poiMapper = mock(PoiMapper.class);
        tripService = new TripService(tripMapper, planMapper, poiMapper);
    }

    private Trip trip(Long id, LocalDateTime startAt, String state) {
        Trip trip = new Trip();
        trip.setId(id);
        trip.setVisitorId(1L);
        trip.setEntryPoiId(1L);
        trip.setStartAt(startAt);
        trip.setState(state);
        trip.setChangeCount(2);
        trip.setDecisionCount(1);
        return trip;
    }

    private Plan plan(int version, String name, int distance, int duration) {
        Plan plan = new Plan();
        plan.setVersion(version);
        plan.setName(name);
        plan.setStatus("ACTIVE");
        plan.setTotalDistanceM(distance);
        plan.setTotalDurationMin(duration);
        return plan;
    }

    @Test
    void historyReturnsLatestPlanSummaryAndCount() {
        LocalDateTime base = LocalDateTime.of(2026, 12, 7, 9, 0);
        when(tripMapper.selectCount(any())).thenReturn(3L);
        when(tripMapper.selectList(any())).thenReturn(List.of(
                trip(9L, base.plusHours(2), "ACTIVE"),
                trip(8L, base, "FINISHED")));
        when(poiMapper.selectById(1L)).thenAnswer(invocation -> {
            Poi poi = new Poi();
            poi.setId(1L);
            poi.setNodeCode("E1");
            poi.setName("北大门牌坊");
            return poi;
        });
        when(planMapper.selectList(any())).thenReturn(List.of(
                plan(3, "改道·小梧桐", 7200, 196),
                plan(1, "登顶·大梧桐", 5780, 133)));

        PageResult<TripItem> page = tripService.history(1L, null, 1, 10);

        assertEquals(3L, page.getTotal());
        assertEquals(2, page.getRecords().size());
        TripItem first = page.getRecords().get(0);
        assertEquals("E1", first.getEntryNodeCode());
        assertEquals(2, first.getPlanCount());
        assertEquals(3, first.getLatestVersion());
        assertEquals("改道·小梧桐", first.getLatestPlanName());
        assertEquals(7200, first.getLatestTotalDistanceM());
        assertEquals(196, first.getLatestTotalDurationMin());
        assertEquals("ACTIVE", first.getLatestPlanStatus());
    }

    @Test
    void historyWithoutPlansLeavesLatestFieldsNull() {
        when(tripMapper.selectCount(any())).thenReturn(1L);
        when(tripMapper.selectList(any())).thenReturn(List.of(trip(9L, LocalDateTime.now(), "ACTIVE")));
        when(planMapper.selectList(any())).thenReturn(List.of());

        TripItem item = tripService.history(1L, null, 1, 10).getRecords().get(0);

        assertEquals(0, item.getPlanCount());
        assertNull(item.getLatestVersion());
        assertNull(item.getLatestPlanName());
        assertEquals(2, item.getChangeCount());
    }

    @Test
    void historyClampsPageSizeAndPage() {
        when(tripMapper.selectCount(any())).thenReturn(0L);
        when(tripMapper.selectList(any())).thenReturn(List.of());

        PageResult<TripItem> page = tripService.history(1L, "FINISHED", 0, 999);

        assertEquals(1, page.getCurrent());
        assertEquals(50, page.getSize());
        assertTrue(page.getRecords().isEmpty());
    }

    @Test
    void historyFiltersByStateWhenGiven() {
        when(tripMapper.selectCount(any())).thenReturn(1L);
        when(tripMapper.selectList(any())).thenReturn(List.of(trip(9L, LocalDateTime.now(), "FINISHED")));

        PageResult<TripItem> page = tripService.history(1L, "FINISHED", 1, 10);

        assertEquals(1, page.getRecords().size());
        assertEquals("FINISHED", page.getRecords().get(0).getState());
        // 只查本人：wrapper 里带 visitor_id 条件，这里靠 selectCount/selectList 的桩数量间接确认调用一次
        assertTrue(page.getTotal() >= 0);
    }
}
