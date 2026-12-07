package com.scenic.guide.modules.guide.service;

import com.scenic.guide.modules.guide.dto.NoticeItem;
import com.scenic.guide.modules.guide.dto.RealtimeItem;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.RealtimeStatus;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.RealtimeStatusMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * RealtimeService 单测：只返回生效中的记录、提示条优先级、超时提醒间隔。
 */
class RealtimeServiceTest {

    private RealtimeStatusMapper mapper;
    private RealtimeService service;

    @BeforeEach
    void setUp() {
        mapper = mock(RealtimeStatusMapper.class);
        service = new RealtimeService(mapper);
    }

    private RealtimeStatus row(Long id, String type, String code, String status, String title,
            LocalDateTime from, LocalDateTime to) {
        RealtimeStatus row = new RealtimeStatus();
        row.setId(id);
        row.setTargetType(type);
        row.setTargetCode(code);
        row.setStatus(status);
        row.setTitle(title);
        row.setDetail(title + " 的说明");
        row.setEffectiveFrom(from);
        row.setEffectiveTo(to);
        row.setOperator("admin");
        return row;
    }

    private Trip activeTrip() {
        Trip trip = new Trip();
        trip.setId(9L);
        trip.setState("ACTIVE");
        return trip;
    }

    private Plan plan(LocalDateTime latestRetreatAt) {
        Plan plan = new Plan();
        plan.setId(50L);
        plan.setTripId(9L);
        plan.setStatus("ACTIVE");
        plan.setLatestRetreatAt(latestRetreatAt);
        return plan;
    }

    @Test
    void activeListSkipsExpiredAndNotYetEffective() {
        LocalDateTime now = LocalDateTime.now();
        when(mapper.selectList(any())).thenReturn(List.of(
                row(1L, "TRAIL", "泰山涧步道", "CLOSED", "泰山涧步道封闭", now.minusDays(1), now.plusDays(1)),
                row(2L, "EDGE", "101", "CLOSED", "已解除的封闭", now.minusDays(3), now.minusHours(1))));

        List<RealtimeItem> items = service.activeList(null, null);

        assertEquals(1, items.size());
        assertEquals("泰山涧步道", items.get(0).getTargetCode());
    }

    @Test
    void activeListFiltersByTargetType() {
        LocalDateTime now = LocalDateTime.now();
        when(mapper.selectList(any())).thenReturn(List.of(
                row(1L, "TRAIL", "泰山涧步道", "CLOSED", "步道封闭", now.minusDays(1), null),
                row(2L, "POI", "H3", "RISK", "好汉坡湿滑", now.minusHours(2), null)));

        assertEquals(1, service.activeList("POI", null).size());
        assertEquals("H3", service.activeList("POI", null).get(0).getTargetCode());
    }

    @Test
    void noticesPutClosureFirstThenOverdueThenRisk() {
        LocalDateTime now = LocalDateTime.now();
        when(mapper.selectList(any())).thenReturn(List.of(
                row(1L, "POI", "H3", "RISK", "好汉坡湿滑", now.minusHours(2), null),
                row(2L, "TRAIL", "泰山涧步道", "CLOSED", "泰山涧步道封闭", now.minusDays(1), null)));
        // 最晚下撤已过 40 分钟
        List<NoticeItem> notices = service.notices(activeTrip(), plan(now.minusMinutes(40)));

        assertEquals(3, notices.size());
        assertEquals("CLOSURE", notices.get(0).getKind());
        assertEquals("OVERDUE", notices.get(1).getKind());
        assertEquals("RISK", notices.get(2).getKind());
    }

    @Test
    void riskNoticeOffersRescheduleAndChange() {
        LocalDateTime now = LocalDateTime.now();
        when(mapper.selectList(any())).thenReturn(List.of(
                row(1L, "TRAIL", "碧桐道", "RISK", "雷雨大风，路面湿滑", now.minusHours(1), null)));

        List<NoticeItem> notices = service.notices(activeTrip(), plan(now.plusHours(2)));

        assertEquals(1, notices.size());
        NoticeItem risk = notices.get(0);
        assertEquals("WARN", risk.getLevel());
        assertEquals(2, risk.getActions().size());
        assertEquals("RESCHEDULE", risk.getActions().get(0).getAction());
        assertEquals("CHANGE", risk.getActions().get(1).getAction());
        assertNull(risk.getRemindAt());
    }

    @Test
    void overdueReminderRoundsUpToNextHalfHour() {
        LocalDateTime now = LocalDateTime.now();
        when(mapper.selectList(any())).thenReturn(List.of());
        // 超时 40 分钟 → 已在第 2 个 30 分钟窗口，下次提醒在 latest + 60
        NoticeItem overdue = service.notices(activeTrip(), plan(now.minusMinutes(40))).get(0);

        assertNotNull(overdue.getRemindAt());
        long gap = java.time.Duration.between(now, overdue.getRemindAt()).toMinutes();
        assertTrue(gap > 0 && gap <= 30, "下次提醒应在 30 分钟内：" + gap);
        assertTrue(overdue.getTitle().contains("40"));
    }

    @Test
    void noOverdueBeforeLatestRetreatOrAfterFinish() {
        LocalDateTime now = LocalDateTime.now();
        when(mapper.selectList(any())).thenReturn(List.of());

        assertTrue(service.notices(activeTrip(), plan(now.plusMinutes(10))).isEmpty());

        Trip finished = activeTrip();
        finished.setState("FINISHED");
        assertTrue(service.notices(finished, plan(now.minusHours(3))).isEmpty());

        assertTrue(service.notices(activeTrip(), plan(null)).isEmpty());
    }
}
