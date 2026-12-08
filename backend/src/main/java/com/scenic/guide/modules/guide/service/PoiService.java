package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.guide.dto.EdgeItem;
import com.scenic.guide.modules.guide.dto.FacilityItem;
import com.scenic.guide.modules.guide.dto.PoiDetail;
import com.scenic.guide.modules.guide.dto.PoiEntryItem;
import com.scenic.guide.modules.guide.dto.PoiHighlightItem;
import com.scenic.guide.modules.guide.dto.PoiNoteData;
import com.scenic.guide.modules.guide.dto.PoiNoteItem;
import com.scenic.guide.modules.guide.entity.Edge;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.PoiNote;
import com.scenic.guide.modules.guide.mapper.EdgeMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.PoiNoteMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 节点与路段只读查询（T-V2-03）：入口锚定列表、节点详情（三档讲解 + 前后路段 + 附近设施）、单档讲解。
 *
 * <p>周边设施的口径：设施名去掉「公厕 / 停车场」等后缀后与节点名互相包含，即视为同处设施，最多返回 5 个。
 * 设施类节点不参与建图，仅用于讲解与提示。</p>
 */
@Service
public class PoiService {

    /** 入口列表中官方入口优先展示。 */
    private static final String GROUP_OFFICIAL = "OFFICIAL";

    private static final String TYPE_ENTRY = "入口";

    private static final String TYPE_FACILITY = "设施";

    private static final int FACILITY_LIMIT = 5;

    /** 设施名后缀，去掉后与节点名比对，判断设施归属哪个节点。 */
    private static final List<String> FACILITY_SUFFIXES = List.of("管理站公厕", "停车场", "公厕");

    /** 讲解三档的顺序与数量，缺档补占位时按这个顺序输出。 */
    private static final List<Integer> NOTE_LEVELS = List.of(1, 2, 3);

    /** 缺档占位文案：明确告诉游客「没收录」，不要留白或复用别的档。 */
    private static final String NOTE_MISSING_TEXT = "暂未收录";

    /** 缺档占位的来源标记，后台按它统计还差哪些档的文案。 */
    private static final String NOTE_MISSING_SOURCE = "资料未收录";

    /** poi 表内联三列的来源标记（poi_note 未落行时的兜底来源）。 */
    private static final String NOTE_INLINE_SOURCE = "poi 表内联字段";

    /**
     * 首页「必看」位（T-V2-29）。
     *
     * <p>不从 {@code sort_no} 取前 N：那条顺序是按路线行进排的，前几个全是岔口与广场，
     * 拿来做「必看」等于把「路上必经点」当成「值得专程看的景」。这里按景观性从核心 20 节点里挑，
     * 顺序即展示顺序——先山顶，再沿途。</p>
     */
    private static final List<String> HIGHLIGHT_CODES =
            List.of("P1", "H3", "P3", "H2", "P12", "P2", "P8", "Y5");

    private final PoiMapper poiMapper;

    private final EdgeMapper edgeMapper;

    private final PoiNoteMapper poiNoteMapper;

    public PoiService(PoiMapper poiMapper, EdgeMapper edgeMapper, PoiNoteMapper poiNoteMapper) {
        this.poiMapper = poiMapper;
        this.edgeMapper = edgeMapper;
        this.poiNoteMapper = poiNoteMapper;
    }

    /**
     * 入口列表：官方 5 个在前、编外 3 个在后，同组按 sortNo 升序。
     *
     * @param entryGroup 可选分组过滤 OFFICIAL / EXTRA
     * @param area       可选景区过滤
     */
    public List<PoiEntryItem> entries(String entryGroup, String area) {
        LambdaQueryWrapper<Poi> wrapper = new LambdaQueryWrapper<Poi>()
                .eq(Poi::getType, TYPE_ENTRY)
                .eq(Poi::getStatus, "ENABLED")
                // 只返回可锚定的入口：T1 泰山涧起点虽为入口类节点，但 entry_group 为空，不作为锚点选项
                .isNotNull(Poi::getEntryGroup);
        if (StringUtils.hasText(entryGroup)) {
            wrapper.eq(Poi::getEntryGroup, entryGroup);
        }
        if (StringUtils.hasText(area)) {
            wrapper.eq(Poi::getArea, area);
        }
        return poiMapper.selectList(wrapper).stream()
                .sorted(Comparator.comparingInt((Poi poi) -> GROUP_OFFICIAL.equals(poi.getEntryGroup()) ? 0 : 1)
                        .thenComparing(poi -> poi.getSortNo() == null ? Integer.MAX_VALUE : poi.getSortNo()))
                .map(this::toEntryItem)
                .toList();
    }

    /** 节点详情：基础信息 + 三档讲解 + 前后路段 + 附近设施。 */
    public PoiDetail detail(Long id) {
        Poi poi = requirePoi(id);
        PoiDetail detail = new PoiDetail();
        fillItem(detail, poi);
        detail.setNoteLine(poi.getNoteLine());
        detail.setNotePara(poi.getNotePara());
        detail.setNoteDeep(poi.getNoteDeep());
        detail.setNotes(notes(poi));
        detail.setPrevEdge(edgeItem(edgeMapper.selectList(new LambdaQueryWrapper<Edge>()
                .eq(Edge::getToPoiId, id)).stream().findFirst().orElse(null)));
        detail.setNextEdge(edgeItem(edgeMapper.selectList(new LambdaQueryWrapper<Edge>()
                .eq(Edge::getFromPoiId, id)).stream().findFirst().orElse(null)));
        detail.setFacilities(facilities(poi));
        return detail;
    }

    /** 单档或三档讲解；level 为空时返回 1/2/3 三档。 */
    public PoiNoteData notesOf(Long id, Integer level) {
        Poi poi = requirePoi(id);
        List<PoiNoteItem> items = notes(poi).stream()
                .filter(item -> level == null || level.equals(item.getLevel()))
                .toList();
        PoiNoteData data = new PoiNoteData();
        data.setPoiId(poi.getId());
        data.setNodeCode(poi.getNodeCode());
        data.setName(poi.getName());
        data.setNotes(items);
        return data;
    }

    // ---------- 内部逻辑 ----------

    /**
     * 首页「必看」列表：固定顺序的 8 处核心节点摘要。
     *
     * <p>节点被后台删除时直接跳过该条，不报错——首页是展示位，少一张卡好过整页 500。</p>
     */
    public List<PoiHighlightItem> highlights() {
        List<Poi> found = poiMapper.selectList(new LambdaQueryWrapper<Poi>()
                .in(Poi::getNodeCode, HIGHLIGHT_CODES));
        Map<String, Poi> byCode = found.stream()
                .collect(Collectors.toMap(Poi::getNodeCode, Function.identity(), (a, b) -> a));
        List<PoiHighlightItem> items = new ArrayList<>();
        for (String code : HIGHLIGHT_CODES) {
            Poi poi = byCode.get(code);
            if (poi == null) {
                continue;
            }
            PoiHighlightItem item = new PoiHighlightItem();
            item.setId(poi.getId());
            item.setNodeCode(poi.getNodeCode());
            item.setName(poi.getName());
            item.setType(poi.getType());
            item.setNoteLine(StringUtils.hasText(poi.getNoteLine()) ? poi.getNoteLine() : null);
            item.setElevM(poi.getElevM());
            items.add(item);
        }
        return items;
    }

    /**
     * 三档恒定（T-V2-17）：1/2/3 三档永远都有返回，缺的档给「暂未收录」占位，绝不编内容。
     *
     * <p>为什么不直接把缺档做成空数组：前端节点卡的「深度」页签只认 level=3 那条，
     * 返回空数组会得到一个白页面，游客无法区分「没写」和「加载失败」。
     * 占位行同时把 source 标成「资料未收录」，便于后台统计还差哪些档。</p>
     */
    private List<PoiNoteItem> notes(Poi poi) {
        List<PoiNote> stored = poiNoteMapper.selectList(new LambdaQueryWrapper<PoiNote>()
                .eq(PoiNote::getPoiId, poi.getId())
                .orderByAsc(PoiNote::getLevel));
        Map<Integer, PoiNoteItem> byLevel = new LinkedHashMap<>();
        for (PoiNote note : stored) {
            // 同档多行只取第一行；空文本按缺档处理，留给内联字段或占位
            if (note.getLevel() != null && StringUtils.hasText(note.getText())) {
                byLevel.putIfAbsent(note.getLevel(), toNoteItem(note));
            }
        }
        List<PoiNoteItem> items = new ArrayList<>(NOTE_LEVELS.size());
        for (Integer level : NOTE_LEVELS) {
            PoiNoteItem item = byLevel.get(level);
            items.add(item == null ? inlineNote(poi, level) : item);
        }
        return items;
    }

    /** poi 表内联三列是同一批文案的落点；内联也没有就给占位，不拿别的节点文案凑数。 */
    private PoiNoteItem inlineNote(Poi poi, int level) {
        String text;
        if (level == 1) {
            text = poi.getNoteLine();
        } else if (level == 2) {
            text = poi.getNotePara();
        } else {
            text = poi.getNoteDeep();
        }
        PoiNoteItem item = new PoiNoteItem();
        item.setPoiId(poi.getId());
        item.setLevel(level);
        item.setText(StringUtils.hasText(text) ? text : NOTE_MISSING_TEXT);
        item.setSource(StringUtils.hasText(text) ? NOTE_INLINE_SOURCE : NOTE_MISSING_SOURCE);
        return item;
    }

    private List<FacilityItem> facilities(Poi poi) {
        if (!StringUtils.hasText(poi.getName())) {
            return List.of();
        }
        List<Poi> candidates = poiMapper.selectList(new LambdaQueryWrapper<Poi>()
                .eq(Poi::getType, TYPE_FACILITY)
                .eq(Poi::getStatus, "ENABLED"));
        return candidates.stream()
                .filter(candidate -> TYPE_FACILITY.equals(candidate.getType()))
                .filter(candidate -> isNearby(poi.getName(), candidate.getName()))
                .sorted(Comparator.comparing(candidate -> candidate.getSortNo() == null ? 0 : candidate.getSortNo()))
                .limit(FACILITY_LIMIT)
                .map(candidate -> {
                    FacilityItem item = new FacilityItem();
                    item.setPoiId(candidate.getId());
                    item.setNodeCode(candidate.getNodeCode());
                    item.setName(candidate.getName());
                    item.setNoteLine(candidate.getNoteLine());
                    return item;
                })
                .toList();
    }

    /**
     * 设施归属判定：设施名去掉「公厕 / 停车场」等后缀后与节点名互相包含即视为同处设施。
     *
     * <p>不用「同登山道」判定——梧桐山北路一条线串了 6.5 公里、十几个节点，
     * 山顶节点会挂上北门停车场的设施，属于噪声。</p>
     */
    private boolean isNearby(String poiName, String facilityName) {
        if (!StringUtils.hasText(facilityName)) {
            return false;
        }
        String base = facilityName;
        for (String suffix : FACILITY_SUFFIXES) {
            if (base.endsWith(suffix)) {
                base = base.substring(0, base.length() - suffix.length());
                break;
            }
        }
        if (facilityName.contains(poiName)) {
            return true;
        }
        return base.length() >= 2 && poiName.contains(base);
    }

    private EdgeItem edgeItem(Edge edge) {
        if (edge == null) {
            return null;
        }
        Map<Long, Poi> poiMap = poiMapOf(List.of(edge.getFromPoiId(), edge.getToPoiId()));
        EdgeItem item = new EdgeItem();
        item.setId(edge.getId());
        item.setFromPoiId(edge.getFromPoiId());
        item.setToPoiId(edge.getToPoiId());
        Poi from = poiMap.get(edge.getFromPoiId());
        Poi to = poiMap.get(edge.getToPoiId());
        if (from != null) {
            item.setFromCode(from.getNodeCode());
            item.setFromName(from.getName());
        }
        if (to != null) {
            item.setToCode(to.getNodeCode());
            item.setToName(to.getName());
        }
        item.setName(edge.getName());
        item.setDistanceM(edge.getDistanceM());
        item.setAscentM(edge.getAscentM());
        item.setDescentM(edge.getDescentM());
        item.setDurationMin(edge.getDurationMin());
        item.setSurface(edge.getSurface());
        item.setDifficulty(edge.getDifficulty());
        item.setSeasonal(isTrue(edge.getSeasonal()));
        item.setClosed(isTrue(edge.getClosed()));
        item.setCloseReason(edge.getCloseReason());
        item.setBidirectional(isTrue(edge.getBidirectional()));
        item.setSourceNote(edge.getSourceNote());
        return item;
    }

    private Map<Long, Poi> poiMapOf(List<Long> ids) {
        List<Long> distinct = ids.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (distinct.isEmpty()) {
            return Map.of();
        }
        return poiMapper.selectList(new LambdaQueryWrapper<Poi>().in(Poi::getId, distinct)).stream()
                .collect(Collectors.toMap(Poi::getId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }

    private boolean isTrue(Integer flag) {
        return flag != null && flag == 1;
    }

    private Poi requirePoi(Long id) {
        Poi poi = poiMapper.selectById(id);
        if (poi == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "节点不存在");
        }
        return poi;
    }

    private void fillItem(PoiEntryItem item, Poi poi) {
        item.setId(poi.getId());
        item.setNodeCode(poi.getNodeCode());
        item.setName(poi.getName());
        item.setType(poi.getType());
        item.setEntryGroup(poi.getEntryGroup());
        item.setArea(poi.getArea());
        item.setTrail(poi.getTrail());
        item.setElevM(poi.getElevM());
        item.setLat(poi.getLat());
        item.setLng(poi.getLng());
        item.setCoordStatus(poi.getCoordStatus());
        item.setTransfer(poi.getTransfer());
        item.setFeature(poi.getFeature());
        item.setSortNo(poi.getSortNo());
    }

    private PoiEntryItem toEntryItem(Poi poi) {
        PoiEntryItem item = new PoiEntryItem();
        fillItem(item, poi);
        return item;
    }

    private void fillItem(PoiDetail item, Poi poi) {
        item.setId(poi.getId());
        item.setNodeCode(poi.getNodeCode());
        item.setName(poi.getName());
        item.setType(poi.getType());
        item.setTrail(poi.getTrail());
        item.setArea(poi.getArea());
        item.setElevM(poi.getElevM());
        item.setLat(poi.getLat());
        item.setLng(poi.getLng());
        item.setCoordStatus(poi.getCoordStatus());
        item.setConfidence(poi.getConfidence());
        item.setSourceNote(poi.getSourceNote());
        item.setEntryGroup(poi.getEntryGroup());
        item.setTransfer(poi.getTransfer());
        item.setFeature(poi.getFeature());
        item.setStatus(poi.getStatus());
    }

    private PoiNoteItem toNoteItem(PoiNote note) {
        PoiNoteItem item = new PoiNoteItem();
        item.setId(note.getId());
        item.setPoiId(note.getPoiId());
        item.setLevel(note.getLevel());
        item.setText(note.getText());
        item.setSource(note.getSource());
        item.setCreatedAt(note.getCreatedAt());
        return item;
    }
}
