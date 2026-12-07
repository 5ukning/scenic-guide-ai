package com.scenic.guide.modules.guide.service;

import com.scenic.guide.modules.guide.entity.Edge;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.RealtimeStatus;
import com.scenic.guide.modules.guide.mapper.EdgeMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.RealtimeStatusMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * GraphService 单测：最短路、封闭剔除（edge.closed 与 realtime TRAIL）、返程折算与最晚下撤时刻。
 */
class GraphServiceTest {

    private EdgeMapper edgeMapper;
    private PoiMapper poiMapper;
    private RealtimeStatusMapper realtimeStatusMapper;
    private GraphService graphService;

    @BeforeEach
    void setUp() {
        edgeMapper = mock(EdgeMapper.class);
        poiMapper = mock(PoiMapper.class);
        realtimeStatusMapper = mock(RealtimeStatusMapper.class);
        graphService = new GraphService(edgeMapper, poiMapper, realtimeStatusMapper);
        when(realtimeStatusMapper.selectList(any())).thenReturn(List.of());
        when(poiMapper.selectList(any())).thenReturn(List.of(
                poi(1L, "E1", "北大门牌坊", "梧桐山北路;泰山涧"),
                poi(2L, "P10", "万花屏", "梧桐山北路"),
                poi(3L, "H1", "凤凰台", "梧桐山北路"),
                poi(4L, "H3", "好汉坡广场", "梧桐山北路"),
                poi(5L, "P1", "大梧桐顶", "梧桐山北路"),
                poi(6L, "T1", "泰山涧起点", "泰山涧")));
        when(edgeMapper.selectList(any())).thenReturn(List.of(
                edge(11L, 1L, 2L, "北路·万花屏前段", 2700, 130, 60, "PAVED", 2, 0),
                edge(12L, 2L, 3L, "北路·万花屏至凤凰台", 500, 40, 10, "PAVED", 2, 0),
                edge(13L, 3L, 4L, "北路·凤凰台至好汉坡广场", 1400, 90, 28, "PAVED", 2, 0),
                edge(14L, 4L, 5L, "好汉坡", 1180, 344, 35, "STEP", 4, 0),
                edge(15L, 1L, 6L, "泰山涧·入园引道", 200, 10, 5, "STEP", 2, 0)));
    }

    private Poi poi(Long id, String code, String name, String trail) {
        Poi poi = new Poi();
        poi.setId(id);
        poi.setNodeCode(code);
        poi.setName(name);
        poi.setType("入口");
        poi.setTrail(trail);
        poi.setStatus("ENABLED");
        return poi;
    }

    private Edge edge(Long id, Long from, Long to, String name, int distance, int ascent, int duration,
            String surface, int difficulty, int closed) {
        Edge edge = new Edge();
        edge.setId(id);
        edge.setFromPoiId(from);
        edge.setToPoiId(to);
        edge.setName(name);
        edge.setDistanceM(distance);
        edge.setAscentM(ascent);
        edge.setDurationMin(duration);
        edge.setSurface(surface);
        edge.setDifficulty(difficulty);
        edge.setSeasonal(0);
        edge.setClosed(closed);
        edge.setBidirectional(1);
        return edge;
    }

    @Test
    void shortestPathSumsDistanceAscentAndDuration() {
        Optional<GraphService.Path> path = graphService.shortestPath(1L, 5L);

        assertTrue(path.isPresent());
        assertEquals(5780, path.get().distanceM());
        assertEquals(604, path.get().ascentM());
        assertEquals(133, path.get().durationMin());
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L), path.get().nodeIds());
    }

    @Test
    void closedEdgeIsRemovedFromGraph() {
        when(edgeMapper.selectList(any())).thenReturn(List.of(
                edge(11L, 1L, 2L, "北路·万花屏前段", 2700, 130, 60, "PAVED", 2, 0),
                edge(12L, 2L, 3L, "北路·万花屏至凤凰台", 500, 40, 10, "PAVED", 2, 1)));

        assertTrue(graphService.shortestPath(1L, 3L).isEmpty());
    }

    @Test
    void closedTrailRemovesAllEdgesOfThatTrail() {
        RealtimeStatus closed = new RealtimeStatus();
        closed.setTargetType("TRAIL");
        closed.setTargetCode("泰山涧");
        closed.setStatus("CLOSED");
        closed.setTitle("泰山涧步道封闭");
        closed.setEffectiveFrom(LocalDateTime.now().minusDays(1));
        when(realtimeStatusMapper.selectList(any())).thenReturn(List.of(closed));

        // E1 → T1 的唯一边属于泰山涧，剔除后不可达
        assertTrue(graphService.shortestPath(1L, 6L).isEmpty());
        // 北路不受影响
        assertTrue(graphService.shortestPath(1L, 5L).isPresent());
    }

    @Test
    void returnDurationIsDownhillDiscountedAndRetreatTimeIsClosingMinusMargin() {
        GraphService.Path path = graphService.shortestPath(1L, 5L).orElseThrow();

        assertEquals(113, graphService.returnDurationMin(path));
        LocalDateTime start = LocalDate.of(2026, 12, 7).atTime(8, 0);
        // 19:00 − 113min = 17:07，再减 30min 安全余量 = 16:37
        assertEquals(LocalDateTime.of(2026, 12, 7, 16, 37), graphService.latestRetreatAt(path, start));
    }

    @Test
    void closedPoiBlocksPassingThrough() {
        RealtimeStatus closedPoi = new RealtimeStatus();
        closedPoi.setTargetType("POI");
        closedPoi.setTargetCode("H3");
        closedPoi.setStatus("CLOSED");
        closedPoi.setEffectiveFrom(LocalDateTime.now().minusHours(1));
        when(realtimeStatusMapper.selectList(any())).thenReturn(List.of(closedPoi));

        assertTrue(graphService.shortestPath(1L, 5L).isEmpty());
        assertFalse(graphService.shortestPath(1L, 3L).isEmpty());
    }
}
