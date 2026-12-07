package com.scenic.guide.modules.guide.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.modules.guide.dto.CheckinRequest;
import com.scenic.guide.modules.guide.dto.GuidanceData;
import com.scenic.guide.modules.guide.dto.ProgressData;
import com.scenic.guide.modules.guide.dto.ProgressUpdateRequest;
import com.scenic.guide.modules.guide.dto.RouteNodeItem;
import com.scenic.guide.modules.guide.entity.Edge;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.PlanLeg;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Progress;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.CheckinLogMapper;
import com.scenic.guide.modules.guide.mapper.EdgeMapper;
import com.scenic.guide.modules.guide.mapper.PlanLegMapper;
import com.scenic.guide.modules.guide.mapper.PlanMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.ProgressMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * ProgressService 单测：跳点打卡、回退拒绝、步数估算口径、数据条单调递减。
 *
 * <p>夹具固定一条两段路线：E1 北大门 → P10 万花屏（2700m / 60min / PAVED）→ P1 大梧桐顶
 * （3080m / 73min / STEP），合计 5780m / 133min。</p>
 */
class ProgressServiceTest {

    private static final long TRIP_ID = 9L;
    private static final long PLAN_ID = 100L;
    private static final long ENTRY_ID = 1L;
    private static final long MID_ID = 2L;
    private static final long SUMMIT_ID = 5L;

    private ProgressMapper progressMapper;
    private PlanMapper planMapper;
    private PlanLegMapper planLegMapper;
    private EdgeMapper edgeMapper;
    private CheckinLogMapper checkinLogMapper;
    private PoiMapper poiMapper;
    private TripService tripService;
    private GraphService graphService;
    private DecisionService decisionService;
    private RealtimeService realtimeService;
    private SplitService splitService;
    private ProgressService progressService;

    private Trip trip;
    private Plan plan;
    private Progress progress;
    private List<PlanLeg> legs;
    private Map<Long, Poi> pois;

    @BeforeEach
    void setUp() {
        progressMapper = mock(ProgressMapper.class);
        planMapper = mock(PlanMapper.class);
        planLegMapper = mock(PlanLegMapper.class);
        edgeMapper = mock(EdgeMapper.class);
        checkinLogMapper = mock(CheckinLogMapper.class);
        decisionService = mock(DecisionService.class);
        poiMapper = mock(PoiMapper.class);
        tripService = mock(TripService.class);
        graphService = mock(GraphService.class);
        realtimeService = mock(RealtimeService.class);
        splitService = mock(SplitService.class);
        when(realtimeService.notices(any(), any())).thenReturn(java.util.List.of());
        when(splitService.context(any(), any())).thenReturn(null);
        progressService = new ProgressService(progressMapper, planMapper, planLegMapper, edgeMapper,
                checkinLogMapper, poiMapper, tripService, graphService, decisionService, realtimeService,
                splitService);

        LocalDateTime start = LocalDateTime.now().minusHours(1);
        trip = new Trip();
        trip.setId(TRIP_ID);
        trip.setVisitorId(1L);
        trip.setEntryPoiId(ENTRY_ID);
        trip.setState("ACTIVE");
        trip.setStartAt(start);

        plan = new Plan();
        plan.setId(PLAN_ID);
        plan.setTripId(TRIP_ID);
        plan.setStatus("ACTIVE");
        plan.setTotalDistanceM(5780);
        plan.setTotalAscentM(604);
        plan.setTotalDurationMin(133);
        plan.setPlannedStartAt(start);

        progress = new Progress();
        progress.setId(1L);
        progress.setTripId(TRIP_ID);
        progress.setPlanId(PLAN_ID);
        progress.setCurrentPoiId(ENTRY_ID);
        progress.setCheckedCodes("E1");
        progress.setWalkedM(0);
        progress.setElapsedS(0);
        progress.setSteps(0);
        progress.setBaseSteps(0);
        progress.setStepsSource("ESTIMATE");
        progress.setUpdatedAt(start);

        legs = List.of(leg(1, ENTRY_ID, MID_ID, 11L, 2700, 130, 60), leg(2, MID_ID, SUMMIT_ID, 12L, 3080, 474, 73));

        Poi entry = poi(ENTRY_ID, "E1", "北大门牌坊", "入口", 80);
        Poi mid = poi(MID_ID, "P10", "万花屏", "观景", 210);
        Poi summit = poi(SUMMIT_ID, "P1", "大梧桐顶", "山峰", 943.7);
        summit.setNoteLine("深圳最高点，山顶可俯瞰盐田港。");
        summit.setNotePara("一段话档讲解。");
        summit.setNoteDeep("深度档讲解。");
        pois = Map.of(ENTRY_ID, entry, MID_ID, mid, SUMMIT_ID, summit);

        when(tripService.activePlan(TRIP_ID)).thenReturn(plan);
        when(planMapper.selectById(PLAN_ID)).thenReturn(plan);
        when(planLegMapper.selectList(any())).thenReturn(legs);
        when(progressMapper.selectOne(any())).thenReturn(progress);
        when(poiMapper.selectById(SUMMIT_ID)).thenReturn(summit);
        when(poiMapper.selectById(MID_ID)).thenReturn(mid);
        when(poiMapper.selectById(ENTRY_ID)).thenReturn(entry);
        when(graphService.pois()).thenReturn(pois);
        when(edgeMapper.selectBatchIds(any())).thenReturn(List.of(
                edge(11L, "PAVED"), edge(12L, "STEP")));
        when(graphService.shortestPath(anyLong(), anyLong()))
                .thenReturn(Optional.of(new GraphService.Path(List.of(), 0, 0, 0)));
    }

    private Poi poi(Long id, String code, String name, String type, double elev) {
        Poi poi = new Poi();
        poi.setId(id);
        poi.setNodeCode(code);
        poi.setName(name);
        poi.setType(type);
        poi.setElevM(BigDecimal.valueOf(elev));
        poi.setStatus("ENABLED");
        return poi;
    }

    private PlanLeg leg(int seq, Long from, Long to, Long edgeId, int distance, int ascent, int duration) {
        PlanLeg leg = new PlanLeg();
        leg.setPlanId(PLAN_ID);
        leg.setSeq(seq);
        leg.setFromPoiId(from);
        leg.setToPoiId(to);
        leg.setEdgeId(edgeId);
        leg.setDistanceM(distance);
        leg.setAscentM(ascent);
        leg.setDurationMin(duration);
        return leg;
    }

    private Edge edge(Long id, String surface) {
        Edge edge = new Edge();
        edge.setId(id);
        edge.setSurface(surface);
        return edge;
    }

    @Test
    void checkinToLaterNodeFillsSkippedNodesAndCountsCumulativeDistance() {
        CheckinRequest request = new CheckinRequest();
        request.setPoiId(SUMMIT_ID);

        ProgressData data = progressService.checkin(trip, request);

        assertEquals(5780, data.getWalkedM(), "跳点打卡按目标节点累计里程计");
        assertEquals(List.of("E1", "P10", "P1"), data.getCheckedCodes(), "中间节点一次性补齐");
        assertEquals("P1", data.getCurrentNodeCode());
        assertEquals("ESTIMATE", data.getStepsSource());
        // 2700m×1300 + 3080m×1700 = 3510 + 5236
        assertEquals(8746, data.getSteps());
        assertNotNull(data.getNodeCard());
        assertEquals(133, data.getNodeCard().getPlannedSegmentMin(), "跳过两段则本段计划为本段之和");
        assertTrue(data.getNodeCard().getActualSegmentMin() >= 59);
    }

    @Test
    void checkinBackwardsIsRejected() {
        progress.setCurrentPoiId(MID_ID);
        progress.setCheckedCodes("E1,P10");
        progress.setWalkedM(2700);

        CheckinRequest request = new CheckinRequest();
        request.setPoiId(ENTRY_ID);

        BusinessException ex = assertThrows(BusinessException.class, () -> progressService.checkin(trip, request));

        assertTrue(ex.getMessage().contains("只能向前打卡"));
    }

    @Test
    void checkinRejectsNodeOutsidePlan() {
        CheckinRequest request = new CheckinRequest();
        request.setNodeCode("Z9");

        BusinessException ex = assertThrows(BusinessException.class, () -> progressService.checkin(trip, request));

        assertTrue(ex.getMessage().contains("节点不存在") || ex.getMessage().contains("不在当前路线"));
    }

    @Test
    void updateRejectsBackwardDistance() {
        progress.setWalkedM(2700);
        ProgressUpdateRequest request = new ProgressUpdateRequest();
        request.setWalkedM(1000);

        BusinessException ex = assertThrows(BusinessException.class, () -> progressService.update(trip, request));

        assertTrue(ex.getMessage().contains("仅支持前进校正"));
    }

    @Test
    void updateAdvancesNodeAndDeductsBaseSteps() {
        progress.setBaseSteps(1200);
        ProgressUpdateRequest request = new ProgressUpdateRequest();
        request.setWalkedM(3000);
        request.setSteps(5000);

        ProgressData data = progressService.update(trip, request);

        assertEquals(3000, data.getWalkedM());
        assertEquals("P10", data.getCurrentNodeCode(), "3000m 已越过第一段末端");
        assertEquals(3800, data.getSteps(), "绝对值 5000 扣除入园前基数 1200");
        assertEquals("WECHAT", data.getStepsSource());
    }

    @Test
    void guidanceRemainingDistanceDecreasesMonotonically() {
        GuidanceData before = progressService.guidance(trip, null);
        assertEquals(5780, before.getDataBar().getRemainingM());
        assertEquals(133, before.getDataBar().getRemainingMin());
        assertTrue(before.getDataBar().getApprox(), "估算步数必须标约");
        assertEquals("ESTIMATE", before.getDataBar().getStepsSource());
        assertEquals(0, before.getDataBar().getSteps());

        CheckinRequest request = new CheckinRequest();
        request.setPoiId(MID_ID);
        progressService.checkin(trip, request);
        GuidanceData after = progressService.guidance(trip, null);

        assertTrue(after.getDataBar().getRemainingM() < before.getDataBar().getRemainingM(), "剩余里程必须递减");
        assertEquals(3080, after.getDataBar().getRemainingM());
        assertEquals(73, after.getDataBar().getRemainingMin());
        assertEquals(3510, after.getDataBar().getSteps());

        List<RouteNodeItem> nodes = after.getNodes();
        assertEquals(3, nodes.size());
        assertEquals("DONE", nodes.get(0).getStatus());
        assertEquals("CURRENT", nodes.get(1).getStatus());
        assertEquals("FUTURE", nodes.get(2).getStatus());
        assertEquals(2700, nodes.get(1).getDistanceFromStartM());
    }

    @Test
    void guidanceMarksFinishActionUnavailableAtEnd() {
        progress.setCurrentPoiId(SUMMIT_ID);
        progress.setCheckedCodes("E1,P10,P1");
        progress.setWalkedM(5780);

        GuidanceData data = progressService.guidance(trip, null);

        assertFalse(data.getActions().stream()
                .filter(action -> "CHECKIN".equals(action.getAction()))
                .findFirst()
                .orElseThrow()
                .getEnabled(), "到终点后不再可打卡");
    }
}
