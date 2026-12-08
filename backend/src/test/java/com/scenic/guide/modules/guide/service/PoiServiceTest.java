package com.scenic.guide.modules.guide.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.modules.guide.dto.PoiDetail;
import com.scenic.guide.modules.guide.dto.PoiEntryItem;
import com.scenic.guide.modules.guide.dto.PoiHighlightItem;
import com.scenic.guide.modules.guide.dto.PoiNoteItem;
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
        // 三档恒定：库里只有 L1/L3，L2 由 poi 内联字段补齐，故仍返回 3 档
        assertEquals(3, detail.getNotes().size());
        assertEquals(2, detail.getNotes().get(1).getLevel());
        assertEquals("一段话讲解", detail.getNotes().get(1).getText());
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
        // 缺档补占位，三档恒定（T-V2-17）
        assertEquals(3, poiService.notesOf(1L, null).getNotes().size());
        assertEquals("暂未收录", poiService.notesOf(1L, 2).getNotes().get(0).getText());
        assertEquals("资料未收录", poiService.notesOf(1L, 2).getNotes().get(0).getSource());
    }

    @Test
    void notesMarkMissingTierInsteadOfLeavingBlank() {
        // 只有一句话的节点（如公厕类设施）：二档、三档都该显式写「暂未收录」，不能返回空档
        Poi toilet = poi(8, "F9", "梧桐亭公厕", "设施", null, "恩上", 0);
        toilet.setNoteLine("恩上梧桐亭旁公厕");
        when(poiMapper.selectById(8L)).thenReturn(toilet);
        when(poiNoteMapper.selectList(any())).thenReturn(List.of());

        List<PoiNoteItem> notes = poiService.notesOf(8L, null).getNotes();

        assertEquals(3, notes.size());
        assertEquals("恩上梧桐亭旁公厕", notes.get(0).getText());
        assertEquals("poi 表内联字段", notes.get(0).getSource());
        assertEquals("暂未收录", notes.get(1).getText());
        assertEquals("暂未收录", notes.get(2).getText());
    }

    @Test
    void notesIgnoreBlankStoredTextAndUseFirstRowPerLevel() {
        // 历史数据里同档可能多行、也可能有空文本：空文本按缺档处理，不覆盖前一行
        Poi p = poi(1, "H2", "蝴蝶谷", "枢纽", null, "十里杜鹃", 0);
        p.setNotePara("内联一段话");
        when(poiMapper.selectById(1L)).thenReturn(p);
        PoiNote blank = new PoiNote();
        blank.setPoiId(1L);
        blank.setLevel(2);
        blank.setText("   ");
        blank.setSource("资料");
        PoiNote first = new PoiNote();
        first.setPoiId(1L);
        first.setLevel(2);
        first.setText("库内一段话");
        first.setSource("资料");
        when(poiNoteMapper.selectList(any())).thenReturn(List.of(blank, first));

        List<PoiNoteItem> notes = poiService.notesOf(1L, 2).getNotes();

        assertEquals(1, notes.size());
        assertEquals("库内一段话", notes.get(0).getText());
    }

    @Test
    void highlightsFollowFixedOrderAndSkipMissingNodes() {
        // 返回值按 HIGHLIGHT_CODES 的顺序排，不听数据库返回顺序；
        // 后台删掉的节点直接跳过，首页少一张卡而不是整页 500。
        Poi summit = poi(14L, "P1", "大梧桐顶", "山峰", null, "梧桐山北路", 10);
        summit.setNoteLine("深圳最高峰 943.7 米");
        summit.setElevM(new BigDecimal("943.7"));
        Poi plaza = poi(11L, "H3", "好汉坡广场", "枢纽", null, "梧桐山北路", 20);
        when(poiMapper.selectList(any())).thenReturn(List.of(plaza, summit));

        List<PoiHighlightItem> items = poiService.highlights();

        assertEquals(2, items.size());
        assertEquals("P1", items.get(0).getNodeCode());
        assertEquals("大梧桐顶", items.get(0).getName());
        assertEquals(new BigDecimal("943.7"), items.get(0).getElevM());
        assertEquals("H3", items.get(1).getNodeCode());
        assertNull(items.get(1).getNoteLine());
    }

    @Test
    void detailThrowsWhenPoiMissing() {
        when(poiMapper.selectById(404L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> poiService.detail(404L));

        assertTrue(ex.getMessage().contains("节点不存在"));
    }
}
