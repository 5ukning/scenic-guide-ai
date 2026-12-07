package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.common.PageResult;
import com.scenic.guide.modules.guide.dto.EdgeItem;
import com.scenic.guide.modules.guide.dto.EdgeSaveRequest;
import com.scenic.guide.modules.guide.dto.PoiItem;
import com.scenic.guide.modules.guide.dto.PoiSaveRequest;
import com.scenic.guide.modules.guide.dto.RealtimeItem;
import com.scenic.guide.modules.guide.dto.RealtimeSaveRequest;
import com.scenic.guide.modules.guide.entity.Edge;
import com.scenic.guide.modules.guide.entity.PlanLeg;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.PoiNote;
import com.scenic.guide.modules.guide.entity.RealtimeStatus;
import com.scenic.guide.modules.guide.mapper.EdgeMapper;
import com.scenic.guide.modules.guide.mapper.PlanLegMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.PoiNoteMapper;
import com.scenic.guide.modules.guide.mapper.RealtimeStatusMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 管理端导览配置维护（A-10 节点与路段 / A-11 实时状态）。
 *
 * <p>三条口径：</p>
 * <ol>
 *   <li>任何写操作后立刻 {@link GraphService#invalidate()} —— 快照缓存默认 60 秒，
 *       但运营改完封闭希望马上生效，不能让人等到自然过期。</li>
 *   <li>被引用就删不掉：节点被 edge / plan_leg 引用、路段被 plan_leg 引用时返回 400 并提示改成 DISABLED / CLOSED，
 *       而不是级联删除把用户的历史行程打穿。</li>
 *   <li>三档讲解以 poi_note 为准（唯一键 poi_id + level），poi 内联列同步写入，
 *       保证节点卡在 poi_note 缺行时的兜底路径也读到同一份文案。</li>
 * </ol>
 */
@Service
public class GuideAdminService {

    /** 讲解档位与 poi 内联列的对应关系。 */
    private static final int[] NOTE_LEVELS = {1, 2, 3};

    private final PoiMapper poiMapper;

    private final EdgeMapper edgeMapper;

    private final PoiNoteMapper poiNoteMapper;

    private final RealtimeStatusMapper realtimeStatusMapper;

    private final PlanLegMapper planLegMapper;

    private final GraphService graphService;

    public GuideAdminService(PoiMapper poiMapper, EdgeMapper edgeMapper, PoiNoteMapper poiNoteMapper,
            RealtimeStatusMapper realtimeStatusMapper, PlanLegMapper planLegMapper, GraphService graphService) {
        this.poiMapper = poiMapper;
        this.edgeMapper = edgeMapper;
        this.poiNoteMapper = poiNoteMapper;
        this.realtimeStatusMapper = realtimeStatusMapper;
        this.planLegMapper = planLegMapper;
        this.graphService = graphService;
    }

    // ==================== 节点 ====================

    /** 分页查询节点：含 DISABLED；keyword 匹配 node_code 或 name。 */
    public PageResult<PoiItem> pagePoi(String keyword, String type, String status, int current, int size) {
        int page = Math.max(1, current);
        int pageSize = Math.min(Math.max(1, size), 100);
        LambdaQueryWrapper<Poi> filter = new LambdaQueryWrapper<Poi>()
                .eq(StringUtils.hasText(type), Poi::getType, type)
                .eq(StringUtils.hasText(status), Poi::getStatus, status)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(Poi::getNodeCode, keyword)
                        .or()
                        .like(Poi::getName, keyword));
        Long total = poiMapper.selectCount(filter);
        List<PoiItem> records = poiMapper.selectList(filter
                        .orderByAsc(Poi::getSortNo)
                        .orderByAsc(Poi::getId)
                        .last("LIMIT " + pageSize + " OFFSET " + (long) (page - 1) * pageSize))
                .stream()
                .map(this::toPoiItem)
                .toList();
        return PageResult.of(records, total == null ? 0 : total, page, pageSize);
    }

    /** 新增或编辑节点；id 为空即新增。 */
    @Transactional
    public PoiItem savePoi(Long id, PoiSaveRequest request) {
        String type = request.getType().trim();
        Poi duplicated = poiMapper.selectOne(new LambdaQueryWrapper<Poi>()
                .eq(Poi::getNodeCode, request.getNodeCode().trim())
                .last("LIMIT 1"));
        if (duplicated != null && !duplicated.getId().equals(id)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "节点编号 " + request.getNodeCode() + " 已存在");
        }
        // 入口分组只对入口类节点有意义，非入口置空避免脏数据混进入口选择页
        String entryGroup = "入口".equals(type) ? trimToNull(request.getEntryGroup()) : null;

        Poi poi;
        if (id == null) {
            poi = new Poi();
        } else {
            poi = poiMapper.selectById(id);
            if (poi == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "节点不存在");
            }
        }
        poi.setNodeCode(request.getNodeCode().trim());
        poi.setName(request.getName().trim());
        poi.setType(type);
        poi.setTrail(trimToNull(request.getTrail()));
        poi.setArea(trimToNull(request.getArea()));
        poi.setElevM(request.getElevM());
        poi.setLat(request.getLat());
        poi.setLng(request.getLng());
        poi.setCoordStatus(StringUtils.hasText(request.getCoordStatus()) ? request.getCoordStatus() : "待标定");
        poi.setConfidence(StringUtils.hasText(request.getConfidence()) ? request.getConfidence() : "中");
        poi.setEntryGroup(entryGroup);
        poi.setTransfer(trimToNull(request.getTransfer()));
        poi.setFeature(trimToNull(request.getFeature()));
        poi.setNoteLine(trimToNull(request.getNoteLine()));
        poi.setNotePara(trimToNull(request.getNotePara()));
        poi.setNoteDeep(trimToNull(request.getNoteDeep()));
        poi.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        poi.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : "ENABLED");
        poi.setUpdatedAt(LocalDateTime.now());
        if (id == null) {
            poiMapper.insert(poi);
        } else {
            poiMapper.updateById(poi);
        }

        upsertNotes(poi, request);
        graphService.invalidate();
        return toPoiItem(poi);
    }

    /** 删除节点；被路段或历史计划引用时拒绝。 */
    @Transactional
    public void deletePoi(Long id) {
        Poi poi = poiMapper.selectById(id);
        if (poi == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "节点不存在");
        }
        Long edges = edgeMapper.selectCount(new LambdaQueryWrapper<Edge>()
                .eq(Edge::getFromPoiId, id)
                .or()
                .eq(Edge::getToPoiId, id));
        Long legs = planLegMapper.selectCount(new LambdaQueryWrapper<PlanLeg>()
                .eq(PlanLeg::getFromPoiId, id)
                .or()
                .eq(PlanLeg::getToPoiId, id));
        if ((edges != null && edges > 0) || (legs != null && legs > 0)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR,
                    "该节点已被路段或历史行程引用，删不掉；请改为停用（DISABLED）");
        }
        poiNoteMapper.delete(new LambdaQueryWrapper<PoiNote>().eq(PoiNote::getPoiId, id));
        poiMapper.deleteById(id);
        graphService.invalidate();
    }

    // ==================== 路段 ====================

    /** 分页查询路段：带 from/to 节点编号与名称、closed 与 closeReason。 */
    public PageResult<EdgeItem> pageEdge(Long fromPoiId, Long toPoiId, String keyword, int current, int size) {
        int page = Math.max(1, current);
        int pageSize = Math.min(Math.max(1, size), 100);
        LambdaQueryWrapper<Edge> filter = new LambdaQueryWrapper<Edge>()
                .eq(fromPoiId != null, Edge::getFromPoiId, fromPoiId)
                .eq(toPoiId != null, Edge::getToPoiId, toPoiId)
                .like(StringUtils.hasText(keyword), Edge::getName, keyword);
        Long total = edgeMapper.selectCount(filter);
        List<Edge> rows = edgeMapper.selectList(filter
                .orderByAsc(Edge::getId)
                .last("LIMIT " + pageSize + " OFFSET " + (long) (page - 1) * pageSize));
        Map<Long, Poi> poiMap = poiMapOf(rows.stream()
                .flatMap(edge -> java.util.stream.Stream.of(edge.getFromPoiId(), edge.getToPoiId()))
                .toList());
        List<EdgeItem> records = new ArrayList<>();
        for (Edge edge : rows) {
            records.add(toEdgeItem(edge, poiMap));
        }
        return PageResult.of(records, total == null ? 0 : total, page, pageSize);
    }

    /** 新增或编辑路段；from + to 唯一。 */
    @Transactional
    public EdgeItem saveEdge(Long id, EdgeSaveRequest request) {
        if (request.getFromPoiId().equals(request.getToPoiId())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "起点和终点不能是同一个节点");
        }
        requirePoi(request.getFromPoiId());
        requirePoi(request.getToPoiId());

        Edge duplicated = edgeMapper.selectOne(new LambdaQueryWrapper<Edge>()
                .eq(Edge::getFromPoiId, request.getFromPoiId())
                .eq(Edge::getToPoiId, request.getToPoiId())
                .last("LIMIT 1"));
        if (duplicated != null && !duplicated.getId().equals(id)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "这两个节点之间已经有路段了，改那一条即可");
        }

        Edge edge;
        if (id == null) {
            edge = new Edge();
        } else {
            edge = edgeMapper.selectById(id);
            if (edge == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "路段不存在");
            }
        }
        edge.setFromPoiId(request.getFromPoiId());
        edge.setToPoiId(request.getToPoiId());
        edge.setName(trimToNull(request.getName()));
        edge.setDistanceM(request.getDistanceM());
        edge.setAscentM(request.getAscentM() == null ? 0 : request.getAscentM());
        edge.setDescentM(request.getDescentM() == null ? 0 : request.getDescentM());
        edge.setDurationMin(request.getDurationMin());
        edge.setSurface(StringUtils.hasText(request.getSurface()) ? request.getSurface() : "MIXED");
        edge.setDifficulty(request.getDifficulty() == null ? 2 : request.getDifficulty());
        edge.setSeasonal(flag(request.getSeasonal()));
        edge.setClosed(flag(request.getClosed()));
        edge.setCloseReason(Boolean.TRUE.equals(request.getClosed()) ? trimToNull(request.getCloseReason()) : null);
        edge.setBidirectional(request.getBidirectional() == null || request.getBidirectional() ? 1 : 0);
        edge.setSourceNote(StringUtils.hasText(request.getSourceNote())
                ? request.getSourceNote() : "管理端维护");
        edge.setUpdatedAt(LocalDateTime.now());
        if (id == null) {
            edgeMapper.insert(edge);
        } else {
            edgeMapper.updateById(edge);
        }
        graphService.invalidate();
        return toEdgeItem(edge, poiMapOf(List.of(edge.getFromPoiId(), edge.getToPoiId())));
    }

    /** 删除路段；被历史计划引用时拒绝（临时管制请用实时状态 CLOSED）。 */
    @Transactional
    public void deleteEdge(Long id) {
        Edge edge = edgeMapper.selectById(id);
        if (edge == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "路段不存在");
        }
        Long legs = planLegMapper.selectCount(new LambdaQueryWrapper<PlanLeg>().eq(PlanLeg::getEdgeId, id));
        if (legs != null && legs > 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR,
                    "该路段已被历史行程引用，删不掉；临时管制请用实时状态标记 CLOSED");
        }
        edgeMapper.deleteById(id);
        graphService.invalidate();
    }

    // ==================== 实时状态 ====================

    /** 分页查询实时状态：管理端返回全部记录，不受生效时间窗过滤。 */
    public PageResult<RealtimeItem> pageRealtime(String targetType, String status, int current, int size) {
        int page = Math.max(1, current);
        int pageSize = Math.min(Math.max(1, size), 100);
        LambdaQueryWrapper<RealtimeStatus> filter = new LambdaQueryWrapper<RealtimeStatus>()
                .eq(StringUtils.hasText(targetType), RealtimeStatus::getTargetType, targetType)
                .eq(StringUtils.hasText(status), RealtimeStatus::getStatus, status);
        Long total = realtimeStatusMapper.selectCount(filter);
        List<RealtimeItem> records = realtimeStatusMapper.selectList(filter
                        .orderByDesc(RealtimeStatus::getEffectiveFrom)
                        .orderByDesc(RealtimeStatus::getId)
                        .last("LIMIT " + pageSize + " OFFSET " + (long) (page - 1) * pageSize))
                .stream()
                .map(this::toRealtimeItem)
                .toList();
        return PageResult.of(records, total == null ? 0 : total, page, pageSize);
    }

    /** 新增或编辑实时状态；写库后立刻失效图缓存，封闭一分钟内生效。 */
    @Transactional
    public RealtimeItem saveRealtime(Long id, RealtimeSaveRequest request) {
        if (request.getEffectiveTo() != null && request.getEffectiveTo().isBefore(request.getEffectiveFrom())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "生效结束时间不能早于开始时间");
        }
        if ("CLOSED".equals(request.getStatus()) && !StringUtils.hasText(request.getTargetCode())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "封闭必须指明对象编号，否则不知道该封哪一段");
        }

        RealtimeStatus row;
        if (id == null) {
            row = new RealtimeStatus();
            row.setCreatedAt(LocalDateTime.now());
            row.setOperator(currentOperator());
        } else {
            row = realtimeStatusMapper.selectById(id);
            if (row == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "记录不存在");
            }
        }
        row.setTargetType(request.getTargetType());
        row.setTargetCode(trimToNull(request.getTargetCode()));
        row.setStatus(request.getStatus());
        row.setTitle(request.getTitle().trim());
        row.setDetail(trimToNull(request.getDetail()));
        row.setEffectiveFrom(request.getEffectiveFrom());
        row.setEffectiveTo(request.getEffectiveTo());
        if (id == null) {
            realtimeStatusMapper.insert(row);
        } else {
            realtimeStatusMapper.updateById(row);
        }
        graphService.invalidate();
        return toRealtimeItem(row);
    }

    /** 删除实时状态（物理删除）；写库后失效图缓存。 */
    @Transactional
    public void deleteRealtime(Long id) {
        RealtimeStatus row = realtimeStatusMapper.selectById(id);
        if (row == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "记录不存在");
        }
        realtimeStatusMapper.deleteById(id);
        graphService.invalidate();
    }

    // ==================== 内部逻辑 ====================

    /**
     * 三档讲解落库：poi_note 有 (poi_id, level) 唯一键，逐档 upsert。
     *
     * <p>只处理非空档位——管理员没填的那一档保持原样，不会被空字符串冲掉。</p>
     */
    private void upsertNotes(Poi poi, PoiSaveRequest request) {
        Map<Integer, String> texts = new LinkedHashMap<>();
        texts.put(1, trimToNull(request.getNoteLine()));
        texts.put(2, trimToNull(request.getNotePara()));
        texts.put(3, trimToNull(request.getNoteDeep()));
        for (int level : NOTE_LEVELS) {
            String text = texts.get(level);
            if (text == null) {
                continue;
            }
            PoiNote stored = poiNoteMapper.selectOne(new LambdaQueryWrapper<PoiNote>()
                    .eq(PoiNote::getPoiId, poi.getId())
                    .eq(PoiNote::getLevel, level)
                    .last("LIMIT 1"));
            if (stored == null) {
                PoiNote note = new PoiNote();
                note.setPoiId(poi.getId());
                note.setLevel(level);
                note.setText(text);
                note.setSource("管理端维护");
                note.setCreatedAt(LocalDateTime.now());
                poiNoteMapper.insert(note);
            } else {
                stored.setText(text);
                poiNoteMapper.updateById(stored);
            }
        }
    }

    /** 录入人：取当前登录账号名，方便追溯是谁开的管制。 */
    private String currentOperator() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? null : authentication.getName();
    }

    private Poi requirePoi(Long id) {
        Poi poi = poiMapper.selectById(id);
        if (poi == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "节点不存在：" + id);
        }
        return poi;
    }

    private Map<Long, Poi> poiMapOf(List<Long> ids) {
        List<Long> distinct = ids.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (distinct.isEmpty()) {
            return Map.of();
        }
        return poiMapper.selectList(new LambdaQueryWrapper<Poi>().in(Poi::getId, distinct)).stream()
                .collect(Collectors.toMap(Poi::getId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }

    private PoiItem toPoiItem(Poi poi) {
        PoiItem item = new PoiItem();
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
        return item;
    }

    private EdgeItem toEdgeItem(Edge edge, Map<Long, Poi> poiMap) {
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
        item.setSeasonal(edge.getSeasonal() != null && edge.getSeasonal() == 1);
        item.setClosed(edge.getClosed() != null && edge.getClosed() == 1);
        item.setCloseReason(edge.getCloseReason());
        item.setBidirectional(edge.getBidirectional() == null || edge.getBidirectional() == 1);
        item.setSourceNote(edge.getSourceNote());
        return item;
    }

    private RealtimeItem toRealtimeItem(RealtimeStatus row) {
        RealtimeItem item = new RealtimeItem();
        item.setId(row.getId());
        item.setTargetType(row.getTargetType());
        item.setTargetCode(row.getTargetCode());
        item.setStatus(row.getStatus());
        item.setTitle(row.getTitle());
        item.setDetail(row.getDetail());
        item.setEffectiveFrom(row.getEffectiveFrom());
        item.setEffectiveTo(row.getEffectiveTo());
        item.setOperator(row.getOperator());
        item.setCreatedAt(row.getCreatedAt());
        return item;
    }

    private Integer flag(Boolean value) {
        return Boolean.TRUE.equals(value) ? 1 : 0;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
