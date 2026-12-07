package com.scenic.guide.modules.guide.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.guide.dto.DataBar;
import com.scenic.guide.modules.guide.dto.GuidanceData;
import com.scenic.guide.modules.guide.dto.NoticeItem;
import com.scenic.guide.modules.guide.dto.RouteNodeItem;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Trip;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * GuideChatContextService 单测：对话上下文只锦上添花，取不到一律返回 null。
 *
 * <p>重点在「不抛错」——把次要功能（问一句）的错误抛到主功能（问答）上，
 * 会让游客连正常提问都用不了。</p>
 */
class GuideChatContextServiceTest {

    private CurrentVisitor currentVisitor;
    private TripService tripService;
    private ProgressService progressService;
    private GraphService graphService;
    private GuideChatContextService service;

    @BeforeEach
    void setUp() {
        currentVisitor = mock(CurrentVisitor.class);
        tripService = mock(TripService.class);
        progressService = mock(ProgressService.class);
        graphService = mock(GraphService.class);
        service = new GuideChatContextService(currentVisitor, tripService, progressService, graphService);
    }

    private Trip trip(Long id, int changeCount) {
        Trip trip = new Trip();
        trip.setId(id);
        trip.setEntryPoiId(1L);
        trip.setChangeCount(changeCount);
        return trip;
    }

    private RouteNodeItem node(String name, String status) {
        RouteNodeItem item = new RouteNodeItem();
        item.setName(name);
        item.setStatus(status);
        return item;
    }

    private NoticeItem notice(String title) {
        NoticeItem item = new NoticeItem();
        item.setKind("CLOSURE");
        item.setLevel("DANGER");
        item.setTitle(title);
        item.setActions(List.of());
        return item;
    }

    private GuidanceData guidance(boolean retreatAvailable) {
        DataBar bar = new DataBar();
        bar.setWalkedM(2700);
        bar.setElapsedS(3600);
        bar.setRemainingM(3080);
        bar.setRemainingMin(72);

        GuidanceData data = new GuidanceData();
        data.setDataBar(bar);
        data.setNodes(List.of(node("万花屏", "CURRENT"), node("大梧桐顶", "FUTURE")));
        data.setRetreatAvailable(retreatAvailable);
        data.setNotices(List.of(notice("泰山涧步道封闭")));
        return data;
    }

    @Test
    void noTripReturnsNull() {
        assertNull(service.context(null, null), "没传行程时不该编造上下文");
    }

    @Test
    void foreignTripReturnsNullInsteadOfThrowing() {
        when(currentVisitor.requireVisitorId()).thenReturn(7L);
        when(tripService.requireOwned(eq(99L), any()))
                .thenThrow(new BusinessException(ErrorCode.FORBIDDEN, "无权访问该行程"));

        assertNull(service.context(99L, null), "别人的行程应静默忽略，不能把问答整段拒掉");
    }

    @Test
    void adminAccountWithoutVisitorReturnsNull() {
        when(currentVisitor.requireVisitorId())
                .thenThrow(new BusinessException(ErrorCode.UNAUTHORIZED, "当前账号不是游客账号"));

        assertNull(service.context(1L, null));
    }

    @Test
    void blockCarriesCurrentNodesRemainingAndRetreatVerdict() {
        Poi entry = new Poi();
        entry.setId(1L);
        entry.setName("北大门牌坊");
        when(currentVisitor.requireVisitorId()).thenReturn(7L);
        when(tripService.requireOwned(eq(1L), eq(7L))).thenReturn(trip(1L, 2));
        when(progressService.guidance(any(), eq(5L))).thenReturn(guidance(true));
        when(graphService.pois()).thenReturn(Map.of(1L, entry));

        GuideChatContextService.Context context = service.context(1L, 5L);
        String block = context.prompt();
        assertTrue(context.brief().contains("你现在在「万花屏」"));
        assertTrue(context.brief().contains("剩余约 3.1 km、约 72 分钟"), context.brief());

        assertTrue(block.contains("入口：北大门牌坊"));
        assertTrue(block.contains("当前所在：万花屏"));
        assertTrue(block.contains("计划目标：大梧桐顶"));
        assertTrue(block.contains("剩余里程约 3.1 km"), block);
        assertTrue(block.contains("剩余耗时约 72 分钟"));
        assertTrue(block.contains("来得及"));
        assertTrue(block.contains("今天已改线 2 次"));
        assertTrue(block.contains("现场提示：泰山涧步道封闭"));
        // 明确的边界声明：这些数字只是背景，不代表对话可以替用户改路线
        assertTrue(block.contains("不能替游客执行任何操作"));
    }

    @Test
    void lateRetreatIsStatedAsAdvice() {
        when(currentVisitor.requireVisitorId()).thenReturn(7L);
        when(tripService.requireOwned(eq(1L), eq(7L))).thenReturn(trip(1L, 0));
        when(progressService.guidance(any(), any())).thenReturn(guidance(false));
        when(graphService.pois()).thenReturn(Map.of());

        GuideChatContextService.Context context = service.context(1L, null);
        String block = context.prompt();
        assertTrue(context.brief().contains("已过最晚下撤时刻，建议就近下撤"), context.brief());

        assertTrue(block.contains("已经偏晚，建议就近下撤"));
        // 没改过线就不提改线次数，避免干扰阅读
        assertTrue(!block.contains("今天已改线"));
    }
}
