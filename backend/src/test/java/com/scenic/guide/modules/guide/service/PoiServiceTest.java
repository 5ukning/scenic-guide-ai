package com.scenic.guide.modules.guide.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.modules.guide.dto.PoiDetail;
import com.scenic.guide.modules.guide.dto.PoiEntryItem;
import com.scenic.guide.modules.guide.entity.Edge;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.PoiNote;
import com.scenic.guide.modules.guide.mapper.EdgeMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.PoiNoteMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * PoiService 单测：入口排序与过滤、节点详情装配、讲解单档过滤。
 */
class PoiServiceTest {

    private PoiMapper poiMapper;
    private EdgeMapper edgeMapper;
    private PoiNoteMapper poiNoteMapper;
    private PoiService poiService;

    @BeforeEach
    void setUp() {
        poiMapper = mock(PoiMapper.class);
        edgeMapper = mock(EdgeMapper.class);
        poiNoteMapper = mock(PoiNoteMapper.class);
        poiService = new PoiService(poiMapper, edgeMapper, poiNoteMapper);
    }

    private Poi poi(long id, String code, String name, String type, String group, String trail, int sortNo) {
        Poi poi = new Poi();
        poi.setId(id);
        poi.setNodeCode(code);
        poi.setName(name);
        poi.setType(type);
        poi.setEntryGroup(group);
        poi.setTrail(trail);
        poi.setSortNo(sortNo);
        poi.setCoordStatus("待标定");
        poi.setConfidence("高");
        poi.setStatus("ENABLED");
        poi.setUpdatedAt(LocalDateTime.of(2026, 12, 7, 10, 0));
        return poi;
    }

    @Test
    void entriesPutsOfficialFirstAndKeepsOrderBySortNo() {
        Poi extra = poi(9, "X1", "恩上公路入口", "入口", "EXTRA", "恩上", 6);
        Poi official2 = poi(2, "E2", "南大门主入口", "入口", "OFFICIAL", "凌云道", 2);
        Poi official1 = poi(1, "E1", "北大门牌坊", "入口", "OFFICIAL", "梧桐山北路;泰山涧", 1);
        when(poiMapper.selectList(any())).thenReturn(List.of(extra, official2, official1));

        List<PoiEntryItem> items = poiService.entries(null, null);

        assertEquals(3, items.size());
        assertEquals("E1", items.get(0).getNodeCode());
        assertEquals("E2", items.get(1).getNodeCode());
        assertEquals("X1", items.get(2).getNodeCode());
        assertEquals("北大门牌坊", items.get(0).getName());
    }

    @Test
    void entriesExcludeNodesWithoutEntryGroup() {
        // T1 泰山涧起点是入口类节点但 entry_group 为空，不应出现在锚点列表（SQL 层已过滤，这里校验映射层不补默认值）
        Poi t1 = poi(4, "T1", "泰山涧起点", "入口", null, "泰山涧", 0);
        when(poiMapper.selectList(any())).thenReturn(List.of(t1));

        List<PoiEntryItem> items = poiService.entries(null, null);

        assertEquals(1, items.size());
        assertNull(items.get(0).getEntryGroup());
    }

    @Test
    void detailAssemblesNotesEdgesAndFacilities() {
        Poi summit = poi(1, "H3", "好汉坡广场", "枢纽", null, "梧桐山北路", 0);
        summit.setElevM(new BigDecimal("600"));
        summit.setNoteLine("深圳最高峰，登顶即鹏城第一峰。");
        summit.setNotePara("一段话讲解");
        summit.setNoteDeep("深度讲解");
        when(poiMapper.selectById(1L)).thenReturn(summit);

        PoiNote deep = new PoiNote();
        deep.setId(3L);
        deep.setPoiId(1L);
        deep.setLevel(3);
        deep.setText("深度讲解");
        deep.setSource("03-核心节点与打卡点.md");
        PoiNote line = new PoiNote();
        line.setId(1L);
        line.setPoiId(1L);
        line.setLevel(1);
        line.setText("深圳最高峰，登顶即鹏城第一峰。");
        line.setSource("03-核心节点与打卡点.md");
        when(poiNoteMapper.selectList(any())).thenReturn(List.of(line, deep));

        Edge in = new Edge();
        in.setId(5L);
        in.setFromPoiId(2L);
        in.setToPoiId(1L);
        in.setName("好汉坡");
        in.setDistanceM(1180);
        in.setAscentM(344);
        in.setDurationMin(35);
        in.setSurface("STEP");
        in.setDifficulty(4);
        in.setSeasonal(0);
        in.setClosed(0);
        in.setBidirectional(1);
        when(edgeMapper.selectList(any())).thenReturn(List.of(in));

        Poi h3 = poi(2, "H3", "好汉坡广场", "枢纽", null, "梧桐山北路", 0);
        Poi toilet = poi(3, "F5", "好汉坡广场公厕", "设施", null, "梧桐山北路", 0);
        when(poiMapper.selectList(any())).thenReturn(List.of(h3, toilet));

        PoiDetail detail = poiService.detail(1L);

        assertEquals("H3", detail.getNodeCode());
        assertEquals(2, detail.getNotes().size());
        assertNotNull(detail.getPrevEdge());
        assertEquals("好汉坡", detail.getPrevEdge().getName());
        assertEquals("H3", detail.getPrevEdge().getFromCode());
        assertEquals(1, detail.getFacilities().size());
        assertEquals("F5", detail.getFacilities().get(0).getNodeCode());
    }

    @Test
    void notesOfFiltersByLevel() {
        Poi p = poi(1, "H3", "好汉坡广场", "枢纽", null, "梧桐山北路", 0);
        when(poiMapper.selectById(1L)).thenReturn(p);
        PoiNote n1 = new PoiNote();
        n1.setPoiId(1L);
        n1.setLevel(1);
        n1.setText("一句话");
        n1.setSource("资料");
        PoiNote n3 = new PoiNote();
        n3.setPoiId(1L);
        n3.setLevel(3);
        n3.setText("深度");
        n3.setSource("资料");
        when(poiNoteMapper.selectList(any())).thenReturn(List.of(n1, n3));

        assertEquals(1, poiService.notesOf(1L, 3).getNotes().size());
        assertEquals(3, poiService.notesOf(1L, 3).getNotes().get(0).getLevel());
        assertEquals(2, poiService.notesOf(1L, null).getNotes().size());
    }

    @Test
    void detailThrowsWhenPoiMissing() {
        when(poiMapper.selectById(404L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> poiService.detail(404L));

        assertTrue(ex.getMessage().contains("节点不存在"));
    }
}
