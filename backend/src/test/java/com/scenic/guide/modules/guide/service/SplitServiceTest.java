package com.scenic.guide.modules.guide.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.modules.guide.dto.PlanSplitRequest;
import com.scenic.guide.modules.guide.dto.SplitContext;
import com.scenic.guide.modules.guide.dto.TripSplitResult;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.PlanLeg;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Progress;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.PlanLegMapper;
import com.scenic.guide.modules.guide.mapper.PlanMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.ProgressMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * SplitService 单测：两条计划两条进度、不计 change_count、汇合提醒时间窗。
 */
class SplitServiceTest {

    private PlanMapper planMapper;
    private PlanLegMapper planLegMapper;
    private ProgressMapper progressMapper;
    private PoiMapper poiMapper;
    private GraphService graphService;
    private TripService tripService;
    private PlanService planService;
    private SplitService splitService;

    private final List<Plan> insertedPlans = new ArrayList<>();
    private final List<PlanLeg> insertedLegs = new ArrayList<>();
    private final List<Progress> insertedProgress = new ArrayList<>();
    /** 原计划已有的分段：selectList 只查它，新插入的段不进这条查询 */
    private final List<PlanLeg> oldPlanLegs = new ArrayList<>();

    @BeforeEach
    void setUp() {
        planMapper = mock(PlanMapper.class);
        planLegMapper = mock(PlanLegMapper.class);
        progressMapper = mock(ProgressMapper.class);
        poiMapper = mock(PoiMapper.class);
        graphService = mock(GraphService.class);
        tripService = mock(TripService.class);
        planService = mock(PlanService.class);
        splitService = new SplitService(planMapper, planLegMapper, progressMapper, poiMapper, graphService,
                tripService, planService);

        when(planMapper.insert(any(Plan.class))).thenAnswer(invocation -> {
            Plan plan = invocation.getArgument(0);
            plan.setId(200L + insertedPlans.size());
            insertedPlans.add(plan);
            return 1;
        });
        when(planLegMapper.insert(any(PlanLeg.class))).thenAnswer(invocation -> {
            insertedLegs.add(invocation.getArgument(0));
            return 1;
        });
        // 生产代码按 plan_id 查，这里的桩按"原计划的分段"返回
        when(planLegMapper.selectList(any())).thenAnswer(invocation -> List.copyOf(oldPlanLegs));
        when(progressMapper.insert(any(Progress.class))).thenAnswer(invocation -> {
            insertedProgress.add(invocation.getArgument(0));
            return 1;
        });
        when(planMapper.selectList(any())).thenReturn(List.of());
        when(planService.detail(org.mockito.ArgumentMatchers.anyLong(), any()))
                .thenReturn(new com.scenic.guide.modules.guide.dto.PlanDetail());
        when(graphService.latestRetreatAt(any(), any())).thenReturn(LocalDateTime.of(2026, 12, 7, 17, 30));
    }

    private Poi poi(Long id, String code, String name) {
        Poi poi = new Poi();
        poi.setId(id);
        poi.setNodeCode(code);
        poi.setName(name);
        poi.setType("枢纽");
        return poi;
    }

    private Trip trip() {
        Trip trip = new Trip();
        trip.setId(9L);
        trip.setVisitorId(1L);
        trip.setEntryPoiId(1L);
        trip.setState("ACTIVE");
        trip.setChangeCount(1);
        trip.setStartAt(LocalDateTime.now().minusHours(1));
        return trip;
    }

    private Plan activePlan(Long id) {
        Plan plan = new Plan();
        plan.setId(id);
        plan.setTripId(9L);
        plan.setVersion(1);
        plan.setStatus("ACTIVE");
        plan.setTargetPoiId(5L);
        return plan;
    }

    private PlanLeg leg(Long planId, int seq, Long from, Long to, int distance, int duration) {
        PlanLeg leg = new PlanLeg();
        leg.setPlanId(planId);
        leg.setSeq(seq);
        leg.setFromPoiId(from);
        leg.setToPoiId(to);
        leg.setEdgeId(10L + seq);
        leg.setDistanceM(distance);
        leg.setAscentM(50);
        leg.setDurationMin(duration);
        leg.setArriveAt(LocalDateTime.now().minusMinutes(30));
        return leg;
    }

    private void givenWalkedToCurrentNode() {
        Plan old = activePlan(50L);
        when(tripService.activePlan(9L)).thenReturn(old);
        // 已走：1 → 2；剩：2 → 5
        oldPlanLegs.add(leg(50L, 1, 1L, 2L, 1000, 20));
        oldPlanLegs.add(leg(50L, 2, 2L, 5L, 2000, 50));

        Progress progress = new Progress();
        progress.setTripId(9L);
        progress.setPlanId(50L);
        progress.setCurrentPoiId(2L);
        progress.setWalkedM(1000);
        progress.setCheckedCodes("E1,P10");
        progress.setSteps(1500);
        progress.setBaseSteps(0);
        progress.setStepsSource("ESTIMATE");
        when(progressMapper.selectOne(any())).thenReturn(progress);
    }

    @Test
    void splitCreatesTwoPlansTwoProgressAndSkipsChangeCount() {
        givenWalkedToCurrentNode();
        when(poiMapper.selectById(3L)).thenReturn(poi(3L, "P4", "小梧桐"));
        when(poiMapper.selectById(5L)).thenReturn(poi(5L, "P1", "大梧桐顶"));
        when(poiMapper.selectById(11L)).thenReturn(poi(11L, "H3", "好汉坡广场"));
        GraphService.Path toP4 = new GraphService.Path(List.of(
                new GraphService.Arc(31L, 2L, 3L, 900, 60, 20, "STEP", 3)), 900, 60, 20);
        GraphService.Path toP1 = new GraphService.Path(List.of(
                new GraphService.Arc(32L, 2L, 5L, 2000, 400, 60, "STEP", 4)), 2000, 400, 60);
        when(graphService.shortestPath(eq(2L), eq(3L))).thenReturn(Optional.of(toP4));
        when(graphService.shortestPath(eq(2L), eq(5L))).thenReturn(Optional.of(toP1));

        Trip trip = trip();
        PlanSplitRequest request = new PlanSplitRequest();
        request.setTargetA(3L);
        request.setTargetB(5L);
        request.setMeetPoiId(11L);
        request.setMeetAt(LocalDateTime.now().plusMinutes(40));

        TripSplitResult result = splitService.split(trip, request);

        assertEquals(2, insertedPlans.size());
        assertEquals("A", insertedPlans.get(0).getGroupTag());
        assertEquals("B", insertedPlans.get(1).getGroupTag());
        assertEquals(11L, insertedPlans.get(0).getMeetPoiId());
        // 两条独立进度，互不共用一行
        assertEquals(2, insertedProgress.size());
        assertTrue(insertedProgress.get(0).getPlanId() != null && insertedProgress.get(1).getPlanId() != null);
        assertFalse(insertedProgress.get(0).getPlanId().equals(insertedProgress.get(1).getPlanId()));
        // 已走段保留：1000 + 各自新段；不计入 change_count
        assertEquals(1900, insertedPlans.get(0).getTotalDistanceM());
        assertEquals(3000, insertedPlans.get(1).getTotalDistanceM());
        assertEquals(1, trip.getChangeCount());
        assertNotNull(result.getMeetAt());
        assertEquals(2, result.getPlans().size());
    }

    @Test
    void splitRejectsSameTargetSegment() {
        givenWalkedToCurrentNode();
        PlanSplitRequest request = new PlanSplitRequest();
        request.setTargetA(3L);
        request.setTargetB(3L);
        request.setMeetPoiId(11L);
        request.setMeetAt(LocalDateTime.now().plusMinutes(30));

        BusinessException ex = assertThrows(BusinessException.class, () -> splitService.split(trip(), request));

        assertTrue(ex.getMessage().contains("同一个节点"));
        assertTrue(insertedPlans.isEmpty());
    }

    @Test
    void splitRejectsWhenAlreadySplit() {
        Plan split = activePlan(50L);
        split.setGroupTag("A");
        when(tripService.activePlan(9L)).thenReturn(split);

        PlanSplitRequest request = new PlanSplitRequest();
        request.setTargetA(3L);
        request.setTargetB(5L);
        request.setMeetPoiId(11L);
        request.setMeetAt(LocalDateTime.now().plusMinutes(30));

        BusinessException ex = assertThrows(BusinessException.class, () -> splitService.split(trip(), request));

        assertTrue(ex.getMessage().contains("已经在分队中"));
    }

    @Test
    void splitRejectsUnreachableTarget() {
        givenWalkedToCurrentNode();
        when(poiMapper.selectById(3L)).thenReturn(poi(3L, "P4", "小梧桐"));
        when(poiMapper.selectById(5L)).thenReturn(poi(5L, "P1", "大梧桐顶"));
        when(poiMapper.selectById(11L)).thenReturn(poi(11L, "H3", "好汉坡广场"));
        when(graphService.shortestPath(eq(2L), eq(3L))).thenReturn(Optional.empty());
        when(graphService.shortestPath(eq(2L), eq(5L))).thenReturn(Optional.empty());

        PlanSplitRequest request = new PlanSplitRequest();
        request.setTargetA(3L);
        request.setTargetB(5L);
        request.setMeetPoiId(11L);
        request.setMeetAt(LocalDateTime.now().plusMinutes(30));

        BusinessException ex = assertThrows(BusinessException.class, () -> splitService.split(trip(), request));

        assertTrue(ex.getMessage().contains("不可达"));
    }

    @Test
    void contextIsNullWhenNotSplit() {
        assertNull(splitService.context(activePlan(50L), new Progress()));
        assertNull(splitService.context(null, new Progress()));
    }

    @Test
    void contextRemindsFifteenMinutesBeforeMeet() {
        Plan plan = activePlan(50L);
        plan.setGroupTag("A");
        plan.setMeetPoiId(11L);
        plan.setMeetAt(LocalDateTime.now().plusMinutes(12));
        when(poiMapper.selectById(11L)).thenReturn(poi(11L, "H3", "好汉坡广场"));

        SplitContext context = splitService.context(plan, new Progress());

        assertEquals("A", context.getGroupTag());
        assertEquals("好汉坡广场", context.getMeetName());
        assertEquals(1, context.getReminders().size());
        assertEquals("SPLIT", context.getReminders().get(0).getKind());
        assertEquals("WARN", context.getReminders().get(0).getLevel());
        assertTrue(context.getReminders().get(0).getTitle().startsWith("还有 "));
        assertTrue(context.getMinutesToMeet() <= 12 && context.getMinutesToMeet() >= 10);
        assertNull(context.getWaitingAdvice());
    }

    @Test
    void contextStaysQuietBeforeTheWindow() {
        Plan plan = activePlan(50L);
        plan.setGroupTag("B");
        plan.setMeetPoiId(11L);
        plan.setMeetAt(LocalDateTime.now().plusMinutes(45));
        when(poiMapper.selectById(11L)).thenReturn(poi(11L, "H3", "好汉坡广场"));

        SplitContext context = splitService.context(plan, new Progress());

        assertTrue(context.getReminders().isEmpty());
        assertTrue(context.getMinutesToMeet() >= 43 && context.getMinutesToMeet() <= 45,
                "45 分钟的汇合时刻应落在 43–45 之间：" + context.getMinutesToMeet());
    }

    @Test
    void contextGivesWaitingAdviceAfterHalfAnHourOverdue() {
        Plan plan = activePlan(50L);
        plan.setGroupTag("A");
        plan.setMeetPoiId(11L);
        plan.setMeetAt(LocalDateTime.now().minusMinutes(40));
        when(poiMapper.selectById(11L)).thenReturn(poi(11L, "H3", "好汉坡广场"));
        Progress progress = new Progress();
        progress.setCurrentPoiId(2L);

        SplitContext context = splitService.context(plan, progress);

        assertEquals("DANGER", context.getReminders().get(0).getLevel());
        assertTrue(context.getReminders().get(0).getTitle().contains("未汇合"));
        assertNotNull(context.getWaitingAdvice());
        assertTrue(context.getWaitingAdvice().contains("不要单独改道"));
        assertFalse(context.getArrivedAtMeet());
    }

    @Test
    void contextAdviceDiffersWhenAlreadyAtMeet() {
        Plan plan = activePlan(50L);
        plan.setGroupTag("B");
        plan.setMeetPoiId(11L);
        plan.setMeetAt(LocalDateTime.now().minusMinutes(35));
        when(poiMapper.selectById(11L)).thenReturn(poi(11L, "H3", "好汉坡广场"));
        Progress progress = new Progress();
        progress.setCurrentPoiId(11L);

        SplitContext context = splitService.context(plan, progress);

        assertTrue(context.getArrivedAtMeet());
        assertTrue(context.getWaitingAdvice().contains("不要上山找人"));
    }
}
