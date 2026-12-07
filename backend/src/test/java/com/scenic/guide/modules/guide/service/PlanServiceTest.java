package com.scenic.guide.modules.guide.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.modules.guide.dto.PlanChangePreview;
import com.scenic.guide.modules.guide.dto.PlanChangeRequest;
import com.scenic.guide.modules.guide.dto.PlanCreateRequest;
import com.scenic.guide.modules.guide.dto.PlanDetail;
import com.scenic.guide.modules.guide.dto.PlanOption;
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
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * PlanService 单测：方案卡生成、半程兜底、计划落库与互斥校验。
 */
class PlanServiceTest {

    private PlanMapper planMapper;
    private PlanLegMapper planLegMapper;
    private ProgressMapper progressMapper;
    private PoiMapper poiMapper;
    private GraphService graphService;
    private TripService tripService;
    private PlanService planService;

    private final List<Plan> insertedPlans = new ArrayList<>();
    private final List<PlanLeg> insertedLegs = new ArrayList<>();
    private final List<Progress> insertedProgress = new ArrayList<>();

    @BeforeEach
    void setUp() {
        planMapper = mock(PlanMapper.class);
        planLegMapper = mock(PlanLegMapper.class);
        progressMapper = mock(ProgressMapper.class);
        poiMapper = mock(PoiMapper.class);
        graphService = mock(GraphService.class);
        tripService = mock(TripService.class);
        planService = new PlanService(planMapper, planLegMapper, progressMapper, poiMapper, graphService,
                tripService);

        when(planMapper.insert(any(Plan.class))).thenAnswer(invocation -> {
            Plan plan = invocation.getArgument(0);
            plan.setId(100L);
            insertedPlans.add(plan);
            return 1;
        });
        when(planLegMapper.insert(any(PlanLeg.class))).thenAnswer(invocation -> {
            insertedLegs.add(invocation.getArgument(0));
            return 1;
        });
        when(progressMapper.insert(any(Progress.class))).thenAnswer(invocation -> {
            insertedProgress.add(invocation.getArgument(0));
            return 1;
        });
        when(planMapper.selectById(100L)).thenAnswer(invocation -> insertedPlans.get(0));
        when(planLegMapper.selectList(any())).thenAnswer(invocation -> insertedLegs);
        when(planMapper.selectOne(any())).thenReturn(null);
        when(planMapper.selectList(any())).thenReturn(List.of());
        when(graphService.latestRetreatAt(any(), any()))
                .thenReturn(LocalDateTime.of(2026, 12, 7, 17, 30));
    }

    private Poi poi(Long id, String code, String name, String type) {
        Poi poi = new Poi();
        poi.setId(id);
        poi.setNodeCode(code);
        poi.setName(name);
        poi.setType(type);
        poi.setTrail("梧桐山北路");
        poi.setStatus("ENABLED");
        return poi;
    }

    private GraphService.Path path(int distance, int ascent, int duration) {
        return new GraphService.Path(List.of(
                new GraphService.Arc(11L, 1L, 2L, 2700, 130, 60, "PAVED", 2),
                new GraphService.Arc(12L, 2L, 5L, 3080, 474, duration - 60, "STEP", 4)), distance, ascent, duration);
    }

    private Trip trip(Long entryId) {
        Trip trip = new Trip();
        trip.setId(9L);
        trip.setVisitorId(1L);
        trip.setEntryPoiId(entryId);
        trip.setState("ACTIVE");
        trip.setStartAt(LocalDateTime.of(2026, 12, 7, 8, 0));
        return trip;
    }

    @Test
    void optionsReturnSummitCardWithTotalsAndSuitability() {
        Poi entry = poi(1L, "E1", "北大门牌坊", "入口");
        when(poiMapper.selectById(1L)).thenReturn(entry);
        when(poiMapper.selectOne(any()))
                .thenReturn(poi(5L, "P1", "大梧桐顶", "山峰"))
                .thenReturn(poi(4L, "H3", "好汉坡广场", "枢纽"));
        when(graphService.shortestPath(1L, 5L)).thenReturn(Optional.of(path(5780, 604, 133)));
        when(graphService.shortestPath(1L, 4L)).thenReturn(Optional.of(path(4600, 260, 98)));
        when(graphService.pois()).thenReturn(Map.of(1L, entry, 2L, poi(2L, "P10", "万花屏", "观景"),
                5L, poi(5L, "P1", "大梧桐顶", "山峰")));

        List<PlanOption> options = planService.options(trip(1L));

        assertEquals(2, options.size(), "E1 只出登顶与半程两张卡，休闲线不对北门开放");
        PlanOption summit = options.get(0);
        assertEquals("SUMMIT", summit.getOptionKey());
        assertTrue(summit.getAvailable());
        assertEquals(5780, summit.getTotalDistanceM());
        assertEquals(604, summit.getTotalAscentM());
        assertEquals(133, summit.getTotalDurationMin());
        assertTrue(summit.getSuitable().contains("挑战"));
        assertTrue(summit.getRisks().stream().anyMatch(risk -> risk.contains("陡坡")));
        assertEquals("HALF", options.get(1).getOptionKey());
    }

    @Test
    void halfOptionFallsBackToXiaoWutongWhenHaohanSquareUnreachable() {
        Poi entry = poi(1L, "E1", "北大门牌坊", "入口");
        when(poiMapper.selectById(1L)).thenReturn(entry);
        when(poiMapper.selectOne(any())).thenReturn(
                poi(5L, "P1", "大梧桐顶", "山峰"),
                poi(4L, "H3", "好汉坡广场", "枢纽"),
                poi(7L, "P4", "小梧桐", "山峰"));
        when(graphService.shortestPath(1L, 5L)).thenReturn(Optional.of(path(5780, 604, 133)));
        when(graphService.shortestPath(1L, 4L)).thenReturn(Optional.empty());
        when(graphService.shortestPath(1L, 7L)).thenReturn(Optional.of(path(3600, 200, 80)));
        when(graphService.activeClosures()).thenReturn(List.of());
        when(graphService.pois()).thenReturn(Map.of());

        List<PlanOption> options = planService.options(trip(1L));

        assertEquals("HALF", options.get(1).getOptionKey());
        assertEquals("半程·小梧桐折返", options.get(1).getName());
        assertEquals(7L, options.get(1).getTargetId());
        assertTrue(options.get(1).getAvailable());
    }

    @Test
    void unavailableOptionKeepsReasonInsteadOfHiding() {
        Poi entry = poi(1L, "E1", "北大门牌坊", "入口");
        when(poiMapper.selectById(1L)).thenReturn(entry);
        when(poiMapper.selectOne(any())).thenReturn(
                poi(5L, "P1", "大梧桐顶", "山峰"),
                poi(4L, "H3", "好汉坡广场", "枢纽"));
        when(graphService.shortestPath(1L, 5L)).thenReturn(Optional.empty());
        when(graphService.shortestPath(1L, 4L)).thenReturn(Optional.empty());
        com.scenic.guide.modules.guide.entity.RealtimeStatus closed =
                new com.scenic.guide.modules.guide.entity.RealtimeStatus();
        closed.setStatus("CLOSED");
        closed.setTitle("泰山涧步道封闭");
        when(graphService.activeClosures()).thenReturn(List.of(closed));

        List<PlanOption> options = planService.options(trip(1L));

        PlanOption summit = options.get(0);
        assertFalse(summit.getAvailable());
        assertEquals("泰山涧步道封闭", summit.getReason());
        assertEquals(0, summit.getTotalDistanceM());
    }

    @Test
    void unavailableReasonListsAllClosuresInsteadOfNamingAWrongOne() {
        // T-V2-26 验收发现：关闭北路时，北路方案被归因成「泰山涧封闭」。
        // 多条封闭并存时无法判定是哪条导致不可达，故列出全部而不是硬指一条。
        Poi entry = poi(1L, "E1", "北大门牌坊", "入口");
        when(poiMapper.selectById(1L)).thenReturn(entry);
        when(poiMapper.selectOne(any())).thenReturn(
                poi(5L, "P1", "大梧桐顶", "山峰"),
                poi(4L, "H3", "好汉坡广场", "枢纽"));
        when(graphService.shortestPath(1L, 5L)).thenReturn(Optional.empty());
        when(graphService.shortestPath(1L, 4L)).thenReturn(Optional.empty());
        com.scenic.guide.modules.guide.entity.RealtimeStatus taishan =
                new com.scenic.guide.modules.guide.entity.RealtimeStatus();
        taishan.setStatus("CLOSED");
        taishan.setTitle("泰山涧步道封闭");
        com.scenic.guide.modules.guide.entity.RealtimeStatus northRoad =
                new com.scenic.guide.modules.guide.entity.RealtimeStatus();
        northRoad.setStatus("CLOSED");
        northRoad.setTitle("梧桐山北路塌方");
        when(graphService.activeClosures()).thenReturn(List.of(taishan, northRoad));

        List<PlanOption> options = planService.options(trip(1L));

        assertFalse(options.get(0).getAvailable());
        assertEquals("受生效封闭影响，暂无可行路线：泰山涧步道封闭、梧桐山北路塌方",
                options.get(0).getReason());
    }

    @Test
    void unavailableReasonWithoutClosureAsksForOnSiteHelp() {
        Poi entry = poi(1L, "E1", "北大门牌坊", "入口");
        when(poiMapper.selectById(1L)).thenReturn(entry);
        when(poiMapper.selectOne(any())).thenReturn(
                poi(5L, "P1", "大梧桐顶", "山峰"),
                poi(4L, "H3", "好汉坡广场", "枢纽"));
        when(graphService.shortestPath(1L, 5L)).thenReturn(Optional.empty());
        when(graphService.shortestPath(1L, 4L)).thenReturn(Optional.empty());
        when(graphService.activeClosures()).thenReturn(List.of());

        List<PlanOption> options = planService.options(trip(1L));

        assertEquals("该入口暂无可行路线，可到现场咨询工作人员", options.get(0).getReason());
    }

    @Test
    void createWritesPlanLegsAndInitialProgress() {
        Poi entry = poi(1L, "E1", "北大门牌坊", "入口");
        Poi target = poi(5L, "P1", "大梧桐顶", "山峰");
        when(poiMapper.selectById(1L)).thenReturn(entry);
        when(poiMapper.selectById(5L)).thenReturn(target);
        when(poiMapper.selectOne(any())).thenReturn(target);
        when(graphService.shortestPath(1L, 5L)).thenReturn(Optional.of(path(5780, 604, 133)));
        when(graphService.pois()).thenReturn(Map.of(1L, entry, 2L, poi(2L, "P10", "万花屏", "观景"),
                5L, target));

        PlanCreateRequest request = new PlanCreateRequest();
        request.setOptionKey("SUMMIT");
        PlanDetail detail = planService.create(trip(1L), request);

        assertEquals(5780, detail.getTotalDistanceM());
        assertEquals("ACTIVE", detail.getStatus());
        assertEquals(2, detail.getLegs().size());
        assertEquals(2, insertedLegs.size());
        assertEquals("大梧桐顶", detail.getLegs().get(1).getToPoi());
        assertEquals(1, insertedProgress.size());
        assertEquals("E1", insertedProgress.get(0).getCheckedCodes());
        assertEquals(LocalDateTime.of(2026, 12, 7, 17, 30), detail.getLatestRetreatAt());
    }

    @Test
    void createRejectsWhenActivePlanExists() {
        when(planMapper.selectOne(any())).thenReturn(new Plan());
        PlanCreateRequest request = new PlanCreateRequest();
        request.setOptionKey("SUMMIT");

        BusinessException ex = assertThrows(BusinessException.class, () -> planService.create(trip(1L), request));

        assertTrue(ex.getMessage().contains("已有进行中的计划"));
    }

    @Test
    void createRejectsUnknownOptionKey() {
        PlanCreateRequest request = new PlanCreateRequest();
        request.setOptionKey("UNKNOWN");

        BusinessException ex = assertThrows(BusinessException.class, () -> planService.create(trip(1L), request));

        assertTrue(ex.getMessage().contains("方案键"));
    }

    @Test
    void detailRejectsPlanOfAnotherTrip() {
        Plan other = new Plan();
        other.setId(200L);
        other.setTripId(999L);
        when(planMapper.selectById(200L)).thenReturn(other);

        BusinessException ex = assertThrows(BusinessException.class, () -> planService.detail(200L, trip(1L)));

        assertTrue(ex.getMessage().contains("计划不存在"));
    }

    @Test
    void changeRejectsSameTargetAsCurrentNode() {
        Plan old = new Plan();
        old.setId(50L);
        old.setTripId(9L);
        old.setStatus("ACTIVE");
        old.setTargetPoiId(5L);
        when(planMapper.selectById(50L)).thenReturn(old);
        Progress progress = new Progress();
        progress.setPlanId(50L);
        progress.setTripId(9L);
        progress.setCurrentPoiId(5L);
        progress.setWalkedM(5780);
        when(progressMapper.selectOne(any())).thenReturn(progress);

        PlanChangeRequest request = new PlanChangeRequest();
        request.setTargetId(5L);
        request.setReason("USER");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> planService.change(trip(1L), 50L, request));

        assertTrue(ex.getMessage().contains("就是当前所在节点"));
    }

    @Test
    void changeRejectsSplitReason() {
        Plan old = new Plan();
        old.setId(50L);
        old.setTripId(9L);
        old.setStatus("ACTIVE");
        when(planMapper.selectById(50L)).thenReturn(old);

        PlanChangeRequest request = new PlanChangeRequest();
        request.setReason("SPLIT");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> planService.change(trip(1L), 50L, request));

        assertTrue(ex.getMessage().contains("split"));
    }

    @Test
    void diffRejectsVersionWithoutBaseline() {
        Plan plan = new Plan();
        plan.setId(51L);
        plan.setTripId(9L);
        plan.setBasedOnId(null);
        when(planMapper.selectById(51L)).thenReturn(plan);

        BusinessException ex = assertThrows(BusinessException.class, () -> planService.diff(trip(1L), 51L, null));

        assertTrue(ex.getMessage().contains("没有可对照"));
    }

    @Test
    void restoreRejectsCurrentActiveVersion() {
        Plan active = new Plan();
        active.setId(52L);
        active.setTripId(9L);
        active.setStatus("ACTIVE");
        when(planMapper.selectById(52L)).thenReturn(active);
        when(tripService.activePlan(9L)).thenReturn(active);

        BusinessException ex = assertThrows(BusinessException.class, () -> planService.restore(trip(1L), 52L));

        assertTrue(ex.getMessage().contains("无需恢复"));
    }

    @Test
    void createUsesDefaultTargetForOptionKey() {
        Poi entry = poi(1L, "E1", "北大门牌坊", "入口");
        when(poiMapper.selectById(1L)).thenReturn(entry);
        when(poiMapper.selectOne(org.mockito.ArgumentMatchers.argThat(
                wrapper -> true))).thenReturn(poi(5L, "P1", "大梧桐顶", "山峰"));
        when(graphService.shortestPath(eq(1L), eq(5L))).thenReturn(Optional.of(path(5780, 604, 133)));
        when(graphService.pois()).thenReturn(Map.of(1L, entry));

        PlanCreateRequest request = new PlanCreateRequest();
        request.setOptionKey("SUMMIT");
        PlanDetail detail = planService.create(trip(1L), request);

        assertEquals(5L, detail.getTargetId());
    }

    @Test
    void previewChangeComputesDiffWithoutPersisting() {
        // 原计划：入口 → 好汉坡 → 大梧桐顶，已走到好汉坡
        Plan old = new Plan();
        old.setId(50L);
        old.setTripId(9L);
        old.setStatus("ACTIVE");
        old.setTargetPoiId(5L);
        old.setTotalDistanceM(5780);
        old.setTotalAscentM(604);
        old.setTotalDurationMin(133);
        when(planMapper.selectById(50L)).thenReturn(old);

        PlanLeg walked = leg(50L, 1, 1L, 2L, 2700, 130, 60);
        PlanLeg remain = leg(50L, 2, 2L, 5L, 3080, 474, 73);
        insertedLegs.addAll(List.of(walked, remain));

        Progress progress = new Progress();
        progress.setTripId(9L);
        progress.setPlanId(50L);
        progress.setCurrentPoiId(2L);
        progress.setWalkedM(2700);
        when(progressMapper.selectOne(any())).thenReturn(progress);

        when(poiMapper.selectById(3L)).thenReturn(poi(3L, "P4", "小梧桐", "山峰"));
        // 从当前节点（好汉坡）改到小梧桐：2 → 3 → 6
        GraphService.Path altPath = new GraphService.Path(List.of(
                new GraphService.Arc(21L, 2L, 3L, 1200, 120, 30, "STEP", 3),
                new GraphService.Arc(22L, 3L, 6L, 800, 80, 25, "PAVED", 2)), 2000, 200, 55);
        when(graphService.shortestPath(eq(2L), eq(3L))).thenReturn(Optional.of(altPath));
        when(graphService.pois()).thenReturn(Map.of());

        PlanChangeRequest request = new PlanChangeRequest();
        request.setTargetId(3L);
        request.setReason("BODY");

        int plansBefore = insertedPlans.size();
        int legsBefore = insertedLegs.size();

        PlanChangePreview preview = planService.previewChange(trip(1L), 50L, request);

        // 一行都不落库：预览不许产生新计划、新分段、新进度
        assertEquals(plansBefore, insertedPlans.size());
        assertEquals(legsBefore, insertedLegs.size());
        assertEquals(0, insertedProgress.size());

        // 预览态没有 ID，前端据此判断「还没生效」
        assertNull(preview.getPlan().getPlanId());
        assertNull(preview.getDiff().getToPlanId());
        assertEquals(50L, preview.getDiff().getFromPlanId());

        // 已走的 1 段保留 + 新路 2 段
        assertEquals(3, preview.getPlan().getLegs().size());
        // 已走段不清零：2700 + 2000
        assertEquals(4700, preview.getPlan().getTotalDistanceM());
        // 原路 5780 → 新路 4700
        assertEquals(-1080, preview.getDiff().getDistanceDeltaM());
        // 原目标的最后一段被放弃
        assertTrue(preview.getDiff().getDroppedNodes().stream()
                .anyMatch(node -> Long.valueOf(5L).equals(node.getPoiId())));
    }

    @Test
    void previewChangeRejectsUnreachableTarget() {
        Plan old = new Plan();
        old.setId(50L);
        old.setTripId(9L);
        old.setStatus("ACTIVE");
        old.setTargetPoiId(5L);
        when(planMapper.selectById(50L)).thenReturn(old);

        Progress progress = new Progress();
        progress.setTripId(9L);
        progress.setPlanId(50L);
        progress.setCurrentPoiId(2L);
        when(progressMapper.selectOne(any())).thenReturn(progress);

        when(poiMapper.selectById(4L)).thenReturn(poi(4L, "P9", "封路点", "岔口"));
        when(graphService.shortestPath(eq(2L), eq(4L))).thenReturn(Optional.empty());

        PlanChangeRequest request = new PlanChangeRequest();
        request.setTargetId(4L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> planService.previewChange(trip(1L), 50L, request));

        assertTrue(ex.getMessage().contains("不可通行"));
        assertTrue(insertedPlans.isEmpty());
    }

    private PlanLeg leg(Long planId, int seq, Long fromId, Long toId, int distance, int ascent, int duration) {
        PlanLeg leg = new PlanLeg();
        leg.setPlanId(planId);
        leg.setSeq(seq);
        leg.setFromPoiId(fromId);
        leg.setToPoiId(toId);
        leg.setEdgeId(10L + seq);
        leg.setDistanceM(distance);
        leg.setAscentM(ascent);
        leg.setDurationMin(duration);
        leg.setArriveAt(LocalDateTime.of(2026, 12, 7, 9, 0).plusMinutes(duration));
        return leg;
    }
}
