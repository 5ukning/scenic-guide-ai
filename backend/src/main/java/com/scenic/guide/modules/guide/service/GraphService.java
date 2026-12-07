package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.modules.guide.entity.Edge;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.RealtimeStatus;
import com.scenic.guide.modules.guide.mapper.EdgeMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.RealtimeStatusMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 路网图服务（T-V2-04）：把 edge 装配成邻接表，提供按耗时最短路（Dijkstra）。
 *
 * <p>封闭口径分三层，任一命中即从图上剔除该边：</p>
 * <ol>
 *   <li>edge.closed = 1（后台直接封路段）；</li>
 *   <li>realtime_status 生效记录 targetType=EDGE / POI；</li>
 *   <li>realtime_status 生效记录 targetType=TRAIL：按登山道名剔除整条道
 *       （edge.name 含该道名，或两端节点 poi.trail 含该道名）。</li>
 * </ol>
 *
 * <p>图快照缓存 60 秒，写操作后可调用 {@link #invalidate()} 立即失效。</p>
 */
@Service
public class GraphService {

    /** 闭园时刻，用于计算最晚下撤时刻。 */
    public static final LocalTime CLOSING_TIME = LocalTime.of(19, 0);

    /** 安全余量（分钟）。 */
    public static final int SAFETY_MARGIN_MIN = 30;

    /** 下行耗时相对上行的折算系数。 */
    private static final double DOWNHILL_FACTOR = 0.85;

    private static final long CACHE_MILLIS = 60_000L;

    private final EdgeMapper edgeMapper;

    private final PoiMapper poiMapper;

    private final RealtimeStatusMapper realtimeStatusMapper;

    private volatile Snapshot snapshot;

    private volatile long builtAt;

    public GraphService(EdgeMapper edgeMapper, PoiMapper poiMapper, RealtimeStatusMapper realtimeStatusMapper) {
        this.edgeMapper = edgeMapper;
        this.poiMapper = poiMapper;
        this.realtimeStatusMapper = realtimeStatusMapper;
    }

    /** 一段有向弧，携带归属路段与分段指标（路面与难度供方案风险与步数估算使用）。 */
    public record Arc(long edgeId, long fromId, long toId, int distanceM, int ascentM, int durationMin,
            String surface, int difficulty) {}

    /** 最短路结果：按途经顺序的弧 + 累计指标。 */
    public record Path(List<Arc> arcs, int distanceM, int ascentM, int durationMin) {

        /** 途经节点序列（含起点与终点）。 */
        public List<Long> nodeIds() {
            List<Long> ids = new ArrayList<>();
            if (arcs.isEmpty()) {
                return ids;
            }
            ids.add(arcs.get(0).fromId());
            for (Arc arc : arcs) {
                ids.add(arc.toId());
            }
            return ids;
        }

        public boolean isEmpty() {
            return arcs.isEmpty();
        }
    }

    /**
     * 图上最短路；不可达返回空。
     *
     * @param fromId 起点节点 ID
     * @param toId   终点节点 ID
     */
    public Optional<Path> shortestPath(long fromId, long toId) {
        Snapshot snap = snapshot();
        if (fromId == toId) {
            return Optional.of(new Path(List.of(), 0, 0, 0));
        }
        if (!snap.adjacency().containsKey(fromId) || !snap.adjacency().containsKey(toId)) {
            return Optional.empty();
        }

        Map<Long, Integer> dist = new HashMap<>();
        Map<Long, Arc> prevArc = new HashMap<>();
        PriorityQueue<long[]> queue = new PriorityQueue<>(Comparator.comparingInt(a -> (int) a[1]));
        dist.put(fromId, 0);
        queue.add(new long[] {fromId, 0});
        Set<Long> settled = new HashSet<>();

        while (!queue.isEmpty()) {
            long[] top = queue.poll();
            long node = top[0];
            if (!settled.add(node)) {
                continue;
            }
            if (node == toId) {
                break;
            }
            for (Arc arc : snap.adjacency().getOrDefault(node, List.of())) {
                if (settled.contains(arc.toId())) {
                    continue;
                }
                int candidate = dist.getOrDefault(node, Integer.MAX_VALUE) + arc.durationMin();
                if (candidate < dist.getOrDefault(arc.toId(), Integer.MAX_VALUE)) {
                    dist.put(arc.toId(), candidate);
                    prevArc.put(arc.toId(), arc);
                    queue.add(new long[] {arc.toId(), candidate});
                }
            }
        }

        if (!prevArc.containsKey(toId)) {
            return Optional.empty();
        }

        Deque<Arc> stack = new ArrayDeque<>();
        long cursor = toId;
        while (cursor != fromId) {
            Arc arc = prevArc.get(cursor);
            if (arc == null) {
                return Optional.empty();
            }
            stack.push(arc);
            cursor = arc.fromId();
        }
        List<Arc> arcs = new ArrayList<>(stack);
        int distance = 0;
        int ascent = 0;
        int duration = 0;
        for (Arc arc : arcs) {
            distance += arc.distanceM();
            ascent += arc.ascentM();
            duration += arc.durationMin();
        }
        return Optional.of(new Path(arcs, distance, ascent, duration));
    }

    /** 返程耗时（下行折算）。 */
    public int returnDurationMin(Path path) {
        return (int) Math.round(path.durationMin() * DOWNHILL_FACTOR);
    }

    /**
     * 最晚下撤时刻 = 闭园 − 返程耗时 − 30 分钟安全余量。
     *
     * @param path    去程路径（返程取同路径下行折算）
     * @param startAt 出发时刻所在日期，用于取当天闭园时间
     */
    public LocalDateTime latestRetreatAt(Path path, LocalDateTime startAt) {
        LocalDateTime closing = startAt.toLocalDate().atTime(CLOSING_TIME);
        return closing.minusMinutes(returnDurationMin(path)).minusMinutes(SAFETY_MARGIN_MIN);
    }

    /** 当前生效的封闭记录（用于给方案置灰写 reason）。 */
    public List<RealtimeStatus> activeClosures() {
        return snapshot().closures();
    }

    /** 立即失效图缓存，供管理端改完路段/实时状态后调用。 */
    public void invalidate() {
        this.snapshot = null;
    }

    // ---------- 内部逻辑 ----------

    private Snapshot snapshot() {
        Snapshot current = snapshot;
        long now = System.currentTimeMillis();
        if (current == null || now - builtAt > CACHE_MILLIS) {
            current = build();
            snapshot = current;
            builtAt = now;
        }
        return current;
    }

    private Snapshot build() {
        List<Edge> edges = edgeMapper.selectList(new LambdaQueryWrapper<Edge>());
        List<Poi> pois = poiMapper.selectList(new LambdaQueryWrapper<Poi>());
        Map<Long, Poi> poiMap = pois.stream()
                .collect(Collectors.toMap(Poi::getId, Function.identity(), (a, b) -> a, HashMap::new));
        List<RealtimeStatus> active = activeRealtime();

        Set<String> closedTrails = new HashSet<>();
        Set<String> closedPoiCodes = new HashSet<>();
        Set<Long> closedEdgeIds = new HashSet<>();
        for (RealtimeStatus status : active) {
            if (!"CLOSED".equals(status.getStatus()) || !StringUtils.hasText(status.getTargetCode())) {
                continue;
            }
            switch (status.getTargetType()) {
                case "TRAIL" -> closedTrails.add(status.getTargetCode());
                case "POI", "ENTRY" -> closedPoiCodes.add(status.getTargetCode());
                case "EDGE" -> {
                    try {
                        closedEdgeIds.add(Long.parseLong(status.getTargetCode()));
                    } catch (NumberFormatException ignored) {
                        // 非法编号忽略，不影响其它边
                    }
                }
                default -> {
                    // NORMAL/RISK 不禁行
                }
            }
        }

        Map<Long, List<Arc>> adjacency = new HashMap<>();
        for (Edge edge : edges) {
            if (edge.getClosed() != null && edge.getClosed() == 1) {
                continue;
            }
            if (closedEdgeIds.contains(edge.getId())) {
                continue;
            }
            Poi from = poiMap.get(edge.getFromPoiId());
            Poi to = poiMap.get(edge.getToPoiId());
            if (from == null || to == null || isDisabled(from) || isDisabled(to)) {
                continue;
            }
            if (closedPoiCodes.contains(from.getNodeCode()) || closedPoiCodes.contains(to.getNodeCode())) {
                continue;
            }
            if (hitClosedTrail(edge, from, to, closedTrails)) {
                continue;
            }
            String surface = StringUtils.hasText(edge.getSurface()) ? edge.getSurface() : "MIXED";
            int difficulty = edge.getDifficulty() == null ? 2 : edge.getDifficulty();
            Arc forward = new Arc(edge.getId(), edge.getFromPoiId(), edge.getToPoiId(),
                    nullToZero(edge.getDistanceM()), nullToZero(edge.getAscentM()), nullToZero(edge.getDurationMin()),
                    surface, difficulty);
            adjacency.computeIfAbsent(forward.fromId(), key -> new ArrayList<>()).add(forward);
            boolean bidirectional = edge.getBidirectional() == null || edge.getBidirectional() == 1;
            if (bidirectional) {
                Arc backward = new Arc(edge.getId(), edge.getToPoiId(), edge.getFromPoiId(),
                        nullToZero(edge.getDistanceM()), 0, nullToZero(edge.getDurationMin()),
                        surface, difficulty);
                adjacency.computeIfAbsent(backward.fromId(), key -> new ArrayList<>()).add(backward);
            }
        }
        return new Snapshot(adjacency, poiMap, active, closedTrails);
    }

    private boolean hitClosedTrail(Edge edge, Poi from, Poi to, Set<String> closedTrails) {
        if (closedTrails.isEmpty()) {
            return false;
        }
        for (String trail : closedTrails) {
            if (StringUtils.hasText(edge.getName()) && edge.getName().contains(trail)) {
                return true;
            }
            // 两端都属于该登山道才算这条道的边：入口常被两条道共用（如 E1 同属北路与泰山涧），
            // 只按单端判定会把整条北路的起点边一起封掉
            if (containsTrail(from.getTrail(), trail) && containsTrail(to.getTrail(), trail)) {
                return true;
            }
        }
        return false;
    }

    private boolean containsTrail(String trailField, String trail) {
        if (!StringUtils.hasText(trailField)) {
            return false;
        }
        for (String item : trailField.split(";")) {
            if (item.strip().equals(trail)) {
                return true;
            }
        }
        return false;
    }

    /** 生效中的实时状态：已开始且未结束。 */
    private List<RealtimeStatus> activeRealtime() {
        LocalDateTime now = LocalDateTime.now();
        return realtimeStatusMapper.selectList(new LambdaQueryWrapper<RealtimeStatus>()
                        .le(RealtimeStatus::getEffectiveFrom, now))
                .stream()
                .filter(status -> status.getEffectiveTo() == null || status.getEffectiveTo().isAfter(now))
                .toList();
    }

    private boolean isDisabled(Poi poi) {
        return "DISABLED".equals(poi.getStatus());
    }

    private int nullToZero(Integer value) {
        return value == null ? 0 : value;
    }

    /** 节点索引（图快照内），供方案与路线条装配名称。 */
    public Map<Long, Poi> pois() {
        return snapshot().poiMap();
    }

    /** 图快照：邻接表 + 节点索引 + 生效封闭记录。 */
    private record Snapshot(Map<Long, List<Arc>> adjacency, Map<Long, Poi> poiMap,
            List<RealtimeStatus> closures, Set<String> closedTrails) {}
}
