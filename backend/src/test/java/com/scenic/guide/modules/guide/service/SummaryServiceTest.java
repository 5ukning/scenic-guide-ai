package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.modules.guide.dto.FinishRequest;
import com.scenic.guide.modules.guide.dto.LegCompareItem;
import com.scenic.guide.modules.guide.dto.ProfilePoint;
import com.scenic.guide.modules.guide.dto.ShareData;
import com.scenic.guide.modules.guide.dto.ShareRoutePoint;
import com.scenic.guide.modules.guide.dto.SummaryData;
import com.scenic.guide.modules.guide.dto.TripDetail;
import com.scenic.guide.modules.guide.entity.CheckinLog;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.PlanLeg;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Progress;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.CheckinLogMapper;
import com.scenic.guide.modules.guide.mapper.PlanLegMapper;
import com.scenic.guide.modules.guide.mapper.PlanMapper;
import com.scenic.guide.modules.guide.mapper.ProgressMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * SummaryService 单测：未完成结算、剖面 visited、逐段实际用时取自打卡日志、分享卡不含坐标。
 *
 * <p>夹具同进度测试：E1 → P10（2700m/60min）→ P1（3080m/73min），行程 08:00 出发。</p>
 */
class SummaryServiceTest {

    private static final long TRIP_ID = 9L;
    private static final long PLAN_ID = 100L;
    private static final long ENTRY_ID = 1L;
    private static final long MID_ID = 2L;
    private static final long SUMMIT_ID = 5L;

    private TripService tripService;
    private PlanMapper planMapper;
    private PlanLegMapper planLegMapper;
    private ProgressMapper progressMapper;
    private CheckinLogMapper checkinLogMapper;
    private GraphService graphService;
    private SummaryService summaryService;

    private Trip trip;
    private Plan plan;
    private Progress progress;

    @BeforeEach
    void setUp() {
        tripService = mock(TripService.class);
        planMapper = mock(PlanMapper.class);
        planLegMapper = mock(PlanLegMapper.class);
        progressMapper = mock(ProgressMapper.class);
        checkinLogMapper = mock(CheckinLogMapper.class);
        graphService = mock(GraphService.class);
        summaryService = new SummaryService(tripService, planMapper, planLegMapper, progressMapper,
                checkinLogMapper, graphService);

        trip = new Trip();
        trip.setId(TRIP_ID);
        trip.setVisitorId(1L);
        trip.setEntryPoiId(ENTRY_ID);
        trip.setState("ACTIVE");
        trip.setStartAt(LocalDateTime.of(2026, 12, 7, 8, 0));

        plan = new Plan();
        plan.setId(PLAN_ID);
        plan.setTripId(TRIP_ID);
        plan.setVersion(1);
        plan.setStatus("ACTIVE");
        plan.setName("登顶·大梧桐");
        plan.setReason("USER");
        plan.setTargetPoiId(SUMMIT_ID);
        plan.setTotalDistanceM(5780);
        plan.setTotalAscentM(604);
        plan.setTotalDurationMin(133);
        plan.setPlannedStartAt(LocalDateTime.of(2026, 12, 7, 8, 0));
        plan.setCreatedAt(LocalDateTime.of(2026, 12, 7, 8, 0));

        progress = new Progress();
        progress.setTripId(TRIP_ID);
        progress.setPlanId(PLAN_ID);
        progress.setCurrentPoiId(MID_ID);
        progress.setCheckedCodes("E1,P10");
        progress.setWalkedM(2700);
        progress.setSteps(3510);
        progress.setStepsSource("ESTIMATE");

        Poi entry = poi(ENTRY_ID, "E1", "北大门牌坊", 80);
        Poi mid = poi(MID_ID, "P10", "万花屏", 210);
        Poi summit = poi(SUMMIT_ID, "P1", "大梧桐顶", 943.7);

        when(planMapper.selectList(any())).thenReturn(List.of(plan));
        when(planMapper.selectById(PLAN_ID)).thenReturn(plan);
        when(progressMapper.selectOne(any())).thenReturn(progress);
        when(planLegMapper.selectList(any())).thenReturn(List.of(
                leg(1, ENTRY_ID, MID_ID, 2700, 130, 60),
                leg(2, MID_ID, SUMMIT_ID, 3080, 474, 73)));
        when(graphService.pois()).thenReturn(Map.of(ENTRY_ID, entry, MID_ID, mid, SUMMIT_ID, summit));
        when(checkinLogMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                log("P10", LocalDateTime.of(2026, 12, 7, 9, 10))));
        when(tripService.detail(TRIP_ID, 1L)).thenReturn(new TripDetail());
    }

    private Poi poi(Long id, String code, String name, double elev) {
        Poi poi = new Poi();
        poi.setId(id);
        poi.setNodeCode(code);
        poi.setName(name);
        poi.setType("节点");
        poi.setElevM(BigDecimal.valueOf(elev));
        poi.setStatus("ENABLED");
        poi.setNoteLine(name + "的一句话讲解");
        return poi;
    }

    private PlanLeg leg(int seq, Long from, Long to, int distance, int ascent, int duration) {
        PlanLeg leg = new PlanLeg();
        leg.setPlanId(PLAN_ID);
        leg.setSeq(seq);
        leg.setFromPoiId(from);
        leg.setToPoiId(to);
        leg.setDistanceM(distance);
        leg.setAscentM(ascent);
        leg.setDurationMin(duration);
        return leg;
    }

    private CheckinLog log(String code, LocalDateTime at) {
        CheckinLog item = new CheckinLog();
        item.setPlanId(PLAN_ID);
        item.setNodeCode(code);
        item.setCheckedAt(at);
        return item;
    }

    @Test
    void summaryOfUnfinishedTripKeepsWalkedData() {
        trip.setEndAt(LocalDateTime.of(2026, 12, 7, 9, 30));

        SummaryData data = summaryService.summary(trip);

        assertFalse(data.getCompleted(), "没到山顶不算完成");
        assertEquals(2700, data.getStats().getTotalDistanceM());
        assertEquals(130, data.getStats().getTotalAscentM());
        assertEquals(90 * 60, data.getStats().getTotalElapsedS());
        assertEquals("ESTIMATE", data.getStats().getStepsSource());
        assertEquals(1, data.getMissed().size(), "只有大梧桐顶未到达，起点不计入遗漏");
        assertEquals("P1", data.getMissed().get(0).getNodeCode());
        assertTrue(data.getDataNote().contains("推算值"));
    }

    @Test
    void profileMarksVisitedAndSegmentMinutesFromCheckinLog() {
        SummaryData data = summaryService.summary(trip);

        List<ProfilePoint> profile = data.getProfile();
        assertEquals(3, profile.size());
        assertTrue(profile.get(0).getVisited());
        assertTrue(profile.get(1).getVisited());
        assertFalse(profile.get(2).getVisited(), "未打卡的节点是「路过未进」");
        assertEquals(2700, profile.get(1).getCumDistanceM());
        assertEquals(70, profile.get(1).getSegmentMinutes(), "08:00 出发、09:10 到万花屏");
        assertNull(profile.get(2).getSegmentMinutes(), "没打卡就没有实际用时，不给编造值");
    }

    @Test
    void legCompareLeavesActualNullForUnwalkedSegment() {
        SummaryData data = summaryService.summary(trip);

        List<LegCompareItem> legs = data.getLegCompare();
        assertEquals(2, legs.size());
        assertEquals(70, legs.get(0).getActualMin());
        assertTrue(legs.get(0).getOver(), "70 分钟超过计划 60 分钟");
        assertNull(legs.get(1).getActualMin());
        assertFalse(legs.get(1).getOver());
    }

    @Test
    void shareCardHasNoCoordinatesAndNormalizedShape() {
        ShareData data = summaryService.share(trip);

        assertEquals("梧桐山 · 走到万花屏", data.getTitle());
        assertFalse(data.getCompleted());
        assertEquals(2, data.getNodeCount());
        assertEquals(3, data.getRouteShape().size());
        ShareRoutePoint first = data.getRouteShape().get(0);
        ShareRoutePoint last = data.getRouteShape().get(data.getRouteShape().size() - 1);
        assertEquals(0, first.getX().doubleValue());
        assertEquals(100, last.getX().doubleValue(), "终点横坐标归一化到 100");
        for (ShareRoutePoint point : data.getRouteShape()) {
            assertTrue(point.getX().doubleValue() >= 0 && point.getX().doubleValue() <= 100);
            assertTrue(point.getY().doubleValue() >= 0 && point.getY().doubleValue() <= 100);
        }
    }

    @Test
    void finishMarksTripFinishedAndPlanCompleted() {
        FinishRequest request = new FinishRequest();
        request.setPlanId(PLAN_ID);

        TripDetail detail = summaryService.finish(trip, request);

        assertEquals("FINISHED", trip.getState());
        assertTrue(trip.getEndAt() != null);
        assertEquals("COMPLETED", plan.getStatus());
        assertTrue(detail != null);
    }

    @Test
    void finishRejectsSecondTime() {
        trip.setState("FINISHED");
        FinishRequest request = new FinishRequest();
        request.setPlanId(PLAN_ID);

        BusinessException ex = assertThrows(BusinessException.class, () -> summaryService.finish(trip, request));

        assertTrue(ex.getMessage().contains("已经结束"));
    }
}
