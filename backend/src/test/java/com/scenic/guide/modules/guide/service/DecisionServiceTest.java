package com.scenic.guide.modules.guide.service;

import com.scenic.guide.modules.guide.dto.DecisionCard;
import com.scenic.guide.modules.guide.dto.DecisionOption;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Progress;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.PlanMapper;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * DecisionService 单测：白名单、≤3 次、H3 撤退提示、时间不够时的报警口径。
 */
class DecisionServiceTest {

    private static final long TRIP_ID = 9L;
    private static final long PLAN_ID = 100L;
    private static final long ENTRY_ID = 1L;
    private static final long H3_ID = 4L;
    private static final long P10_ID = 2L;
    private static final long SUMMIT_ID = 5L;
    private static final long P4_ID = 7L;
    private static final long E4_ID = 8L;

    private PlanMapper planMapper;
    private ProgressMapper progressMapper;
    private TripService tripService;
    private GraphService graphService;
    private DecisionService decisionService;

    private Trip trip;
    private Plan plan;
    private Progress progress;

    @BeforeEach
    void setUp() {
        planMapper = mock(PlanMapper.class);
        progressMapper = mock(ProgressMapper.class);
        tripService = mock(TripService.class);
        graphService = mock(GraphService.class);
        decisionService = new DecisionService(planMapper, progressMapper, tripService, graphService);

        trip = new Trip();
        trip.setId(TRIP_ID);
        trip.setVisitorId(1L);
        trip.setEntryPoiId(ENTRY_ID);
        trip.setState("ACTIVE");
        trip.setStartAt(LocalDateTime.now().minusHours(2));
        trip.setDecisionCount(0);

        plan = new Plan();
        plan.setId(PLAN_ID);
        plan.setTripId(TRIP_ID);
        plan.setStatus("ACTIVE");
        plan.setTargetPoiId(SUMMIT_ID);
        plan.setExitPoiId(ENTRY_ID);
        plan.setTotalDistanceM(5780);
        plan.setTotalDurationMin(133);

        progress = new Progress();
        progress.setTripId(TRIP_ID);
        progress.setPlanId(PLAN_ID);
        progress.setCurrentPoiId(H3_ID);
        progress.setWalkedM(4600);
        progress.setCheckedCodes("E1,P10,H1,H2,H3");

        Poi entry = poi(ENTRY_ID, "E1", "北大门牌坊");
        entry.setEntryGroup("OFFICIAL");
        Poi p10 = poi(P10_ID, "P10", "万花屏");
        Poi h3 = poi(H3_ID, "H3", "好汉坡广场");
        Poi p4 = poi(P4_ID, "P4", "小梧桐");
        Poi summit = poi(SUMMIT_ID, "P1", "大梧桐顶");
        Poi xiutong = poi(E4_ID, "E4", "秀桐道口");
        xiutong.setEntryGroup("OFFICIAL");

        when(tripService.activePlan(TRIP_ID)).thenReturn(plan);
        when(planMapper.selectById(PLAN_ID)).thenReturn(plan);
        when(progressMapper.selectOne(any())).thenReturn(progress);
        when(graphService.pois()).thenReturn(Map.of(ENTRY_ID, entry, P10_ID, p10, H3_ID, h3, P4_ID, p4,
                SUMMIT_ID, summit, E4_ID, xiutong));
        when(graphService.shortestPath(anyLong(), anyLong()))
                .thenReturn(Optional.of(path(1000, 100, 30)));
        // 换线 = 换下山口：秀桐道口可达且比原路返回近；入口是长的下撤路
        when(graphService.shortestPath(H3_ID, E4_ID)).thenReturn(Optional.of(path(1400, 0, 25)));
        when(graphService.shortestPath(H3_ID, ENTRY_ID)).thenReturn(Optional.of(path(4600, 0, 90)));
        when(graphService.returnDurationMin(any())).thenReturn(26);
        when(graphService.latestRetreatAt(any(), any()))
                .thenReturn(LocalDateTime.now().plusHours(2));
    }

    /** 单段路径：Path.isEmpty() 判的是弧列表，桩里必须给至少一段弧，否则会被当成不可达。 */
    private GraphService.Path path(int distance, int ascent, int duration) {
        return new GraphService.Path(List.of(
                new GraphService.Arc(1L, H3_ID, SUMMIT_ID, distance, ascent, duration, "STEP", 4)),
                distance, ascent, duration);
    }

    private Poi poi(Long id, String code, String name) {
        Poi poi = new Poi();
        poi.setId(id);
        poi.setNodeCode(code);
        poi.setName(name);
        poi.setType("枢纽");
        poi.setElevM(BigDecimal.valueOf(600));
        poi.setStatus("ENABLED");
        return poi;
    }

    @Test
    void cardIsOfferedOnHubWithThreeOptions() {
        DecisionCard card = decisionService.peek(trip, PLAN_ID, H3_ID);

        assertEquals("H3", card.getNodeCode());
        assertEquals("最后一次轻松撤退", card.getTitle(), "H3 必须是最后一次轻松撤退");
        assertTrue(card.getOptions().stream().anyMatch(option -> "CONTINUE".equals(option.getAction())));
        assertTrue(card.getOptions().stream().anyMatch(option -> "BACK".equals(option.getAction())));
        assertTrue(card.getOptions().stream().anyMatch(option -> "CHANGE".equals(option.getAction())));
        DecisionOption back = card.getOptions().stream()
                .filter(option -> "BACK".equals(option.getAction())).findFirst().orElseThrow();
        assertEquals(26, back.getDurationMin(), "折返按上行耗时的 0.85 折算");
        assertTrue(back.getGiveUp().contains("大梧桐顶"));
        DecisionOption change = card.getOptions().stream()
                .filter(option -> "CHANGE".equals(option.getAction())).findFirst().orElseThrow();
        assertEquals(E4_ID, change.getTargetId());
        assertTrue(change.getLabel().contains("下山"));
    }

    @Test
    void peekWithoutPoiIdReturnsNullToAvoidRepeatPopups() {
        assertNull(decisionService.peek(trip, PLAN_ID, null), "刷新行进页不应反复弹同一张卡");
    }

    @Test
    void nonHubNodeGetsNoCard() {
        assertNull(decisionService.peek(trip, PLAN_ID, P10_ID));
    }

    @Test
    void offerStopsAfterThreeCards() {
        trip.setDecisionCount(3);

        Poi h3 = graphService.pois().get(H3_ID);
        assertNull(decisionService.offerOnCheckin(trip, plan, progress, h3));
        assertNull(decisionService.peek(trip, PLAN_ID, H3_ID));
        assertEquals(3, trip.getDecisionCount(), "已满 3 次不再增加");
    }

    @Test
    void offerIncrementsDecisionCount() {
        Poi h3 = graphService.pois().get(H3_ID);

        DecisionCard card = decisionService.offerOnCheckin(trip, plan, progress, h3);

        assertTrue(card != null);
        assertEquals(1, trip.getDecisionCount());
    }

    @Test
    void peekDoesNotConsumeQuota() {
        decisionService.peek(trip, PLAN_ID, H3_ID);
        decisionService.peek(trip, PLAN_ID, H3_ID);

        assertEquals(0, trip.getDecisionCount(), "查询不消耗额度，否则刷新几次就没了");
    }

    @Test
    void reasonMentionsTimeWhenRetreatDeadlineIsClose() {
        when(graphService.latestRetreatAt(any(), any())).thenReturn(LocalDateTime.now().plusMinutes(12));

        DecisionCard card = decisionService.peek(trip, PLAN_ID, H3_ID);

        assertTrue(card.getReason().contains("时间不够"));
        assertTrue(card.getRemainingBeforeWarnMin() < 30);
    }

    @Test
    void reasonMentionsBodyAfterLongWalk() {
        DecisionCard card = decisionService.peek(trip, PLAN_ID, H3_ID);

        assertTrue(card.getReason().contains("体力"));
        assertFalse(card.getReason().contains("时间不够"));
    }
}
