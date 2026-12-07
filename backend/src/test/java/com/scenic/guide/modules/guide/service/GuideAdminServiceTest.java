package com.scenic.guide.modules.guide.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.modules.guide.dto.EdgeSaveRequest;
import com.scenic.guide.modules.guide.dto.PoiItem;
import com.scenic.guide.modules.guide.dto.PoiSaveRequest;
import com.scenic.guide.modules.guide.dto.RealtimeSaveRequest;
import com.scenic.guide.modules.guide.entity.Edge;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.PoiNote;
import com.scenic.guide.modules.guide.entity.RealtimeStatus;
import com.scenic.guide.modules.guide.mapper.EdgeMapper;
import com.scenic.guide.modules.guide.mapper.PlanLegMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.PoiNoteMapper;
import com.scenic.guide.modules.guide.mapper.RealtimeStatusMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GuideAdminService 单测：节点/路段/实时状态的校验与缓存失效口径。
 *
 * <p>重点不在 CRUD 本身，而在三件容易出错的事：被引用不能删、封闭必须指明对象、
 * 任何写操作后图缓存立刻失效。</p>
 */
class GuideAdminServiceTest {

    private PoiMapper poiMapper;
    private EdgeMapper edgeMapper;
    private PoiNoteMapper poiNoteMapper;
    private RealtimeStatusMapper realtimeStatusMapper;
    private PlanLegMapper planLegMapper;
    private GraphService graphService;
    private GuideAdminService service;

    private final List<PoiNote> insertedNotes = new ArrayList<>();

    @BeforeEach
    void setUp() {
        poiMapper = mock(PoiMapper.class);
        edgeMapper = mock(EdgeMapper.class);
        poiNoteMapper = mock(PoiNoteMapper.class);
        realtimeStatusMapper = mock(RealtimeStatusMapper.class);
        planLegMapper = mock(PlanLegMapper.class);
        graphService = mock(GraphService.class);
        service = new GuideAdminService(poiMapper, edgeMapper, poiNoteMapper, realtimeStatusMapper,
                planLegMapper, graphService);
        when(poiNoteMapper.insert(any(PoiNote.class))).thenAnswer(invocation -> {
            insertedNotes.add(invocation.getArgument(0));
            return 1;
        });
    }

    private PoiSaveRequest poiRequest(String nodeCode, String type) {
        PoiSaveRequest request = new PoiSaveRequest();
        request.setNodeCode(nodeCode);
        request.setName("测试节点");
        request.setType(type);
        request.setNoteLine("一句话测试");
        request.setNotePara("一段话测试");
        request.setNoteDeep("深度测试");
        return request;
    }

    @Test
    void createPoiWritesThreeNoteLevelsAndInvalidatesGraph() {
        when(poiMapper.selectOne(any())).thenReturn(null);
        when(poiNoteMapper.selectOne(any())).thenReturn(null);
        when(poiMapper.insert(any(Poi.class))).thenAnswer(invocation -> {
            Poi poi = invocation.getArgument(0);
            poi.setId(99L);
            return 1;
        });

        PoiItem item = service.savePoi(null, poiRequest("T9", "观景"));

        assertEquals(99L, item.getId());
        assertEquals("T9", item.getNodeCode());
        // 三档讲解各落一行
        assertEquals(3, insertedNotes.size());
        assertEquals(List.of(1, 2, 3), insertedNotes.stream().map(PoiNote::getLevel).toList());
        assertTrue(insertedNotes.stream().allMatch(note -> "管理端维护".equals(note.getSource())));
        verify(graphService, times(1)).invalidate();
    }

    @Test
    void duplicateNodeCodeRejected() {
        Poi existing = new Poi();
        existing.setId(1L);
        existing.setNodeCode("E1");
        when(poiMapper.selectOne(any())).thenReturn(existing);

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.savePoi(null, poiRequest("E1", "入口")));
        assertTrue(error.getMessage().contains("已存在"));
        verify(poiMapper, never()).insert(any(Poi.class));
    }

    @Test
    void nonEntryNodeDropsEntryGroup() {
        when(poiMapper.selectOne(any())).thenReturn(null);
        when(poiNoteMapper.selectOne(any())).thenReturn(null);
        when(poiMapper.insert(any(Poi.class))).thenAnswer(invocation -> {
            Poi poi = invocation.getArgument(0);
            poi.setId(100L);
            return 1;
        });

        PoiSaveRequest request = poiRequest("V1", "观景");
        request.setEntryGroup("OFFICIAL");
        PoiItem item = service.savePoi(null, request);

        assertNull(item.getEntryGroup(), "非入口类节点不该带入口分组，否则会混进入口选择页");
    }

    @Test
    void deleteReferencedPoiRefused() {
        Poi poi = new Poi();
        poi.setId(5L);
        when(poiMapper.selectById(5L)).thenReturn(poi);
        when(edgeMapper.selectCount(any())).thenReturn(2L);
        when(planLegMapper.selectCount(any())).thenReturn(0L);

        BusinessException error = assertThrows(BusinessException.class, () -> service.deletePoi(5L));
        assertTrue(error.getMessage().contains("停用"));
        verify(poiMapper, never()).deleteById(5L);
    }

    @Test
    void deleteReferencedEdgeRefused() {
        Edge edge = new Edge();
        edge.setId(7L);
        when(edgeMapper.selectById(7L)).thenReturn(edge);
        when(planLegMapper.selectCount(any())).thenReturn(3L);

        BusinessException error = assertThrows(BusinessException.class, () -> service.deleteEdge(7L));
        assertTrue(error.getMessage().contains("CLOSED"), "要提示改用实时状态封闭，而不是让人硬删");
        verify(edgeMapper, never()).deleteById(7L);
    }

    @Test
    void closedRealtimeRequiresTargetCode() {
        RealtimeSaveRequest request = new RealtimeSaveRequest();
        request.setTargetType("TRAIL");
        request.setStatus("CLOSED");
        request.setTitle("泰山涧步道封闭");
        request.setEffectiveFrom(LocalDateTime.now());

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.saveRealtime(null, request));
        assertTrue(error.getMessage().contains("对象编号"));
        verify(realtimeStatusMapper, never()).insert(any(RealtimeStatus.class));
    }

    @Test
    void realtimeInvalidatesGraphImmediately() {
        when(realtimeStatusMapper.insert(any(RealtimeStatus.class))).thenAnswer(invocation -> {
            RealtimeStatus row = invocation.getArgument(0);
            row.setId(3L);
            return 1;
        });

        RealtimeSaveRequest request = new RealtimeSaveRequest();
        request.setTargetType("TRAIL");
        request.setTargetCode("泰山涧");
        request.setStatus("CLOSED");
        request.setTitle("泰山涧步道封闭");
        request.setEffectiveFrom(LocalDateTime.now());

        service.saveRealtime(null, request);

        // 运营改完封闭要马上生效，不能等 60 秒快照自然过期
        verify(graphService, times(1)).invalidate();
    }

    @Test
    void realtimeEndBeforeStartRejected() {
        RealtimeSaveRequest request = new RealtimeSaveRequest();
        request.setTargetType("POI");
        request.setTargetCode("P1");
        request.setStatus("RISK");
        request.setTitle("大风");
        request.setEffectiveFrom(LocalDateTime.now());
        request.setEffectiveTo(LocalDateTime.now().minusHours(1));

        assertThrows(BusinessException.class, () -> service.saveRealtime(null, request));
    }

    @Test
    void edgeRejectsSameEndpoint() {
        EdgeSaveRequest request = new EdgeSaveRequest();
        request.setFromPoiId(1L);
        request.setToPoiId(1L);
        request.setDistanceM(100);
        request.setDurationMin(10);
        request.setSourceNote("测试");

        assertThrows(BusinessException.class, () -> service.saveEdge(null, request));
        verify(edgeMapper, never()).insert(any(Edge.class));
    }

    @Test
    void closedEdgeClearsReasonWhenOpened() {
        Poi from = new Poi();
        from.setId(1L);
        from.setNodeCode("E1");
        from.setName("北大门牌坊");
        Poi to = new Poi();
        to.setId(2L);
        to.setNodeCode("H1");
        to.setName("梧桐山北路");
        when(poiMapper.selectById(1L)).thenReturn(from);
        when(poiMapper.selectById(2L)).thenReturn(to);
        when(poiMapper.selectList(any())).thenReturn(List.of(from, to));
        when(edgeMapper.selectOne(any())).thenReturn(null);
        when(edgeMapper.insert(any(Edge.class))).thenAnswer(invocation -> {
            Edge edge = invocation.getArgument(0);
            edge.setId(11L);
            return 1;
        });

        EdgeSaveRequest request = new EdgeSaveRequest();
        request.setFromPoiId(1L);
        request.setToPoiId(2L);
        request.setDistanceM(1200);
        request.setDurationMin(30);
        request.setClosed(false);
        request.setCloseReason("上次封闭留下的原因");
        request.setSourceNote("测试");

        service.saveEdge(null, request);

        ArgumentCaptor<Edge> captor = ArgumentCaptor.forClass(Edge.class);
        verify(edgeMapper).insert(captor.capture());
        // 重新开放时不能留着旧原因，否则前台会显示「已开放」却带着封闭说明
        assertNull(captor.getValue().getCloseReason());
        assertEquals(0, captor.getValue().getClosed());
    }
}
