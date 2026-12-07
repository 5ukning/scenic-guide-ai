package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.guide.dto.FinishRequest;
import com.scenic.guide.modules.guide.dto.LegCompareItem;
import com.scenic.guide.modules.guide.dto.MissedItem;
import com.scenic.guide.modules.guide.dto.PlanChangeItem;
import com.scenic.guide.modules.guide.dto.ProfilePoint;
import com.scenic.guide.modules.guide.dto.ShareData;
import com.scenic.guide.modules.guide.dto.ShareRoutePoint;
import com.scenic.guide.modules.guide.dto.SummaryData;
import com.scenic.guide.modules.guide.dto.SummaryStat;
import com.scenic.guide.modules.guide.dto.TripDetail;
import com.scenic.guide.modules.guide.entity.CheckinLog;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.PlanLeg;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Progress;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.CheckinLogMapper;
import com.scenic.guide.modules.guide.mapper.PlanLegMapper;
import com.scenic.guide.modules.guide.mapper.PlanMapper;
import com.scenic.guide.modules.guide.mapper.ProgressMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 结算（T-V2-11）：结束行程、成绩单、分享卡。
 *
 * <p>三条口径：</p>
 * <ul>
 *   <li><b>未完成也能结算</b>：只要行程存在就允许结束，{@code completed} 只表示是否到达目标节点，
 *       已走数据一条不删。</li>
 *   <li><b>逐段实际用时来自打卡日志</b>：相邻两站 {@code checkin_log.checked_at} 相减；
 *       没有记录的段返回 null，前端显示「—」，绝不按比例分摊造假。</li>
 *   <li><b>分享卡不含位置</b>：只给成绩与归一化到 0–100 的路线形状，不返回任何经纬度。</li>
 * </ul>
 */
@Service
public class SummaryService {

    private static final String DATA_NOTE =
            "里程与爬升为按节点表分段累加的推算值；步数为按里程估算的约数，非传感器实测；用时来自系统时钟。";

    private final TripService tripService;

    private final PlanMapper planMapper;

    private final PlanLegMapper planLegMapper;

    private final ProgressMapper progressMapper;

    private final CheckinLogMapper checkinLogMapper;

    private final GraphService graphService;

    public SummaryService(TripService tripService, PlanMapper planMapper, PlanLegMapper planLegMapper,
            ProgressMapper progressMapper, CheckinLogMapper checkinLogMapper, GraphService graphService) {
        this.tripService = tripService;
        this.planMapper = planMapper;
        this.planLegMapper = planLegMapper;
        this.progressMapper = progressMapper;
        this.checkinLogMapper = checkinLogMapper;
        this.graphService = graphService;
    }

    /** 结束行程：写 end_at、trip 置 FINISHED、当前计划置 COMPLETED；不要求目标可达。 */
    @Transactional
    public TripDetail finish(Trip trip, FinishRequest request) {
        if (!"ACTIVE".equals(trip.getState())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "行程已经结束");
        }
        Plan plan = request.getPlanId() != null
                ? planMapper.selectById(request.getPlanId())
                : tripService.activePlan(trip.getId());
        if (plan == null || !plan.getTripId().equals(trip.getId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "计划不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if ("ACTIVE".equals(plan.getStatus())) {
            plan.setStatus("COMPLETED");
            planMapper.updateById(plan);
        }
        trip.setState("FINISHED");
        trip.setEndAt(now);
        tripService.touch(trip);
        return tripService.detail(trip.getId(), trip.getVisitorId());
    }

    /** 成绩单。 */
    public SummaryData summary(Trip trip) {
        Context ctx = context(trip);
        List<String> checked = splitCodes(ctx.progress().getCheckedCodes());
        Map<String, LocalDateTime> arrivals = arrivals(ctx);

        SummaryData data = new SummaryData();
        data.setTripId(trip.getId());
        data.setCompleted(checked.contains(nodeCode(ctx, ctx.plan().getTargetPoiId())));
        data.setStats(stats(trip, ctx, checked));
        data.setProfile(profile(ctx, checked, arrivals));
        data.setLegCompare(legCompare(ctx, arrivals));
        data.setChanges(changes(trip));
        data.setMissed(missed(ctx, checked));
        data.setNextSuggestion(suggestion(trip, ctx, checked));
        data.setDataNote(DATA_NOTE);
        return data;
    }

    /** 分享卡：只含成绩与归一化路线形状，不含坐标。 */
    public ShareData share(Trip trip) {
        Context ctx = context(trip);
        List<String> checked = splitCodes(ctx.progress().getCheckedCodes());
        boolean completed = checked.contains(nodeCode(ctx, ctx.plan().getTargetPoiId()));

        ShareData data = new ShareData();
        data.setTripId(trip.getId());
        data.setCompleted(completed);
        data.setStartAt(trip.getStartAt());
        data.setEndAt(trip.getEndAt());
        data.setStats(stats(trip, ctx, checked));
        data.setNodeCount(checked.size());
        data.setTitle(completed ? "梧桐山 · 登顶成功" : "梧桐山 · 走到" + currentNodeName(ctx));
        data.setRouteShape(routeShape(ctx));
        data.setDataNote("里程与爬升为图上推算值；路线形状为归一化示意，不含真实坐标。");
        return data;
    }

    // ---------- 内部逻辑 ----------

    /** 结算上下文：行程当前（或最近）版本的计划、进度、分段与节点。 */
    private Context context(Trip trip) {
        List<Plan> plans = planMapper.selectList(new LambdaQueryWrapper<Plan>()
                .eq(Plan::getTripId, trip.getId())
                .orderByDesc(Plan::getVersion));
        if (plans.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "该行程还没有生成过计划，无法结算");
        }
        Plan plan = plans.get(0);
        Progress progress = progressMapper.selectOne(new LambdaQueryWrapper<Progress>()
                .eq(Progress::getPlanId, plan.getId())
                .last("LIMIT 1"));
        if (progress == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "该计划没有进度记录");
        }
        List<PlanLeg> legs = planLegMapper.selectList(new LambdaQueryWrapper<PlanLeg>()
                .eq(PlanLeg::getPlanId, plan.getId())
                .orderByAsc(PlanLeg::getSeq));
        List<Long> chain = new ArrayList<>();
        if (!legs.isEmpty()) {
            chain.add(legs.get(0).getFromPoiId());
            for (PlanLeg leg : legs) {
                chain.add(leg.getToPoiId());
            }
        }
        return new Context(plan, progress, legs, chain, graphService.pois());
    }

    /** 节点编号 → 到达时刻；起点用行程开始时间兜底。 */
    private Map<String, LocalDateTime> arrivals(Context ctx) {
        Map<String, LocalDateTime> arrivals = new HashMap<>();
        List<CheckinLog> logs = checkinLogMapper.selectList(new LambdaQueryWrapper<CheckinLog>()
                .eq(CheckinLog::getPlanId, ctx.plan().getId())
                .orderByAsc(CheckinLog::getCheckedAt));
        for (CheckinLog log : logs) {
            arrivals.putIfAbsent(log.getNodeCode(), log.getCheckedAt());
        }
        if (!ctx.chain().isEmpty()) {
            Poi entry = ctx.pois().get(ctx.chain().get(0));
            if (entry != null) {
                arrivals.putIfAbsent(entry.getNodeCode(), ctx.plan().getPlannedStartAt());
            }
        }
        return arrivals;
    }

    private SummaryStat stats(Trip trip, Context ctx, List<String> checked) {
        int covered = coveredIndex(ctx, checked);
        int distance = 0;
        int ascent = 0;
        for (int i = 0; i < covered; i++) {
            distance += nullToZero(ctx.legs().get(i).getDistanceM());
            ascent += nullToZero(ctx.legs().get(i).getAscentM());
        }
        SummaryStat stat = new SummaryStat();
        stat.setTotalDistanceM(distance);
        stat.setTotalAscentM(ascent);
        stat.setTotalElapsedS((int) Math.max(0, Duration.between(trip.getStartAt(),
                trip.getEndAt() == null ? LocalDateTime.now() : trip.getEndAt()).getSeconds()));
        boolean estimated = !"WECHAT".equals(ctx.progress().getStepsSource())
                && !"SENSOR".equals(ctx.progress().getStepsSource());
        stat.setSteps(nullToZero(ctx.progress().getSteps()));
        stat.setStepsSource(estimated ? "ESTIMATE" : ctx.progress().getStepsSource());
        return stat;
    }

    private List<ProfilePoint> profile(Context ctx, List<String> checked, Map<String, LocalDateTime> arrivals) {
        List<ProfilePoint> points = new ArrayList<>();
        int cumulative = 0;
        for (int i = 0; i < ctx.chain().size(); i++) {
            if (i > 0) {
                cumulative += nullToZero(ctx.legs().get(i - 1).getDistanceM());
            }
            Poi poi = ctx.pois().get(ctx.chain().get(i));
            if (poi == null) {
                continue;
            }
            ProfilePoint point = new ProfilePoint();
            point.setNodeCode(poi.getNodeCode());
            point.setName(poi.getName());
            point.setElevM(poi.getElevM());
            point.setCumDistanceM(cumulative);
            point.setVisited(checked.contains(poi.getNodeCode()));
            point.setSegmentMinutes(segmentMinutes(ctx, i, arrivals));
            points.add(point);
        }
        return points;
    }

    /** 到第 i 个节点这一段的实际用时；缺任一端时刻就返回 null。 */
    private Integer segmentMinutes(Context ctx, int index, Map<String, LocalDateTime> arrivals) {
        if (index == 0) {
            return 0;
        }
        Poi from = ctx.pois().get(ctx.chain().get(index - 1));
        Poi to = ctx.pois().get(ctx.chain().get(index));
        if (from == null || to == null) {
            return null;
        }
        LocalDateTime start = arrivals.get(from.getNodeCode());
        LocalDateTime end = arrivals.get(to.getNodeCode());
        if (start == null || end == null) {
            return null;
        }
        return (int) Math.max(0, Duration.between(start, end).toMinutes());
    }

    private List<LegCompareItem> legCompare(Context ctx, Map<String, LocalDateTime> arrivals) {
        List<LegCompareItem> items = new ArrayList<>();
        for (int i = 0; i < ctx.legs().size(); i++) {
            PlanLeg leg = ctx.legs().get(i);
            Poi from = ctx.pois().get(leg.getFromPoiId());
            Poi to = ctx.pois().get(leg.getToPoiId());
            LegCompareItem item = new LegCompareItem();
            item.setSeq(leg.getSeq());
            item.setFromName(from == null ? null : from.getName());
            item.setToName(to == null ? null : to.getName());
            item.setPlannedMin(nullToZero(leg.getDurationMin()));
            Integer actual = segmentMinutes(ctx, i + 1, arrivals);
            item.setActualMin(actual);
            item.setOver(actual != null && actual > nullToZero(leg.getDurationMin()));
            items.add(item);
        }
        return items;
    }

    private List<PlanChangeItem> changes(Trip trip) {
        List<Plan> plans = planMapper.selectList(new LambdaQueryWrapper<Plan>()
                .eq(Plan::getTripId, trip.getId())
                .orderByAsc(Plan::getVersion));
        List<PlanChangeItem> items = new ArrayList<>();
        for (Plan plan : plans) {
            PlanChangeItem item = new PlanChangeItem();
            item.setVersion(plan.getVersion());
            item.setReason(plan.getReason());
            item.setName(plan.getName());
            item.setCreatedAt(plan.getCreatedAt());
            items.add(item);
        }
        return items;
    }

    private List<MissedItem> missed(Context ctx, List<String> checked) {
        List<MissedItem> items = new ArrayList<>();
        for (int i = 1; i < ctx.chain().size(); i++) {
            Poi poi = ctx.pois().get(ctx.chain().get(i));
            if (poi == null || checked.contains(poi.getNodeCode())) {
                continue;
            }
            MissedItem item = new MissedItem();
            item.setPoiId(poi.getId());
            item.setNodeCode(poi.getNodeCode());
            item.setName(poi.getName());
            item.setOneLine(poi.getNoteLine());
            items.add(item);
        }
        return items;
    }

    /**
     * 下次推荐：只按完成度与实际/预计用时比值分档，不看兴趣标签。
     */
    private String suggestion(Trip trip, Context ctx, List<String> checked) {
        boolean completed = checked.contains(nodeCode(ctx, ctx.plan().getTargetPoiId()));
        long elapsedMin = Math.max(0, Duration.between(trip.getStartAt(),
                trip.getEndAt() == null ? LocalDateTime.now() : trip.getEndAt()).toMinutes());
        int plannedTotal = nullToZero(ctx.plan().getTotalDurationMin());
        double ratio = plannedTotal == 0 ? 0 : (double) elapsedMin / plannedTotal;

        if (completed && ratio <= 1.1) {
            return "登顶比预计还快一点，下次可把北路上去、碧桐道下来的连穿走一遍；记得仍按 19:00 闭园倒推出发时间。";
        }
        if (completed) {
            return String.format("完成目标但比预计多用约 %d 分钟，下次提前一小时出发，或在好汉坡广场做一次「继续/折返」判断。",
                    Math.round(elapsedMin - plannedTotal));
        }
        int covered = coveredIndex(ctx, checked);
        double walkedRatio = ctx.legs().isEmpty() ? 0
                : (double) covered / ctx.legs().size();
        if (walkedRatio >= 0.6) {
            return "已经走了大半程，下次把出发时间提前，并把目标定在好汉坡广场——上去看情况再决定要不要登顶。";
        }
        if (walkedRatio > 0) {
            return "这次只走了不到六成，下次选半程方案先适应节奏，别一上来就按登顶的里程算时间。";
        }
        return "这次几乎没推进，下次从北大门出发走到凤凰台就折返，先把节奏和装备试出来。";
    }

    /** 已走到的最后一个节点在链上的位置（0 表示还在起点）。 */
    private int coveredIndex(Context ctx, List<String> checked) {
        int covered = 0;
        for (int i = 0; i < ctx.chain().size(); i++) {
            Poi poi = ctx.pois().get(ctx.chain().get(i));
            if (poi != null && checked.contains(poi.getNodeCode())) {
                covered = i;
            }
        }
        return covered;
    }

    /** 归一化路线形状：x 按累计里程、y 按海拔区间映射到 0–100。 */
    private List<ShareRoutePoint> routeShape(Context ctx) {
        List<ProfilePoint> points = new ArrayList<>();
        int cumulative = 0;
        for (int i = 0; i < ctx.chain().size(); i++) {
            if (i > 0) {
                cumulative += nullToZero(ctx.legs().get(i - 1).getDistanceM());
            }
            Poi poi = ctx.pois().get(ctx.chain().get(i));
            // 没有海拔的节点不画：形状图宁可少几个点，也不要用 0 或插值把线拉平
            if (poi == null || poi.getElevM() == null) {
                continue;
            }
            ProfilePoint point = new ProfilePoint();
            point.setCumDistanceM(cumulative);
            point.setElevM(poi.getElevM());
            points.add(point);
        }
        List<ShareRoutePoint> shape = new ArrayList<>();
        if (points.isEmpty()) {
            return shape;
        }
        double maxDistance = points.get(points.size() - 1).getCumDistanceM();
        double minElev = points.stream().map(ProfilePoint::getElevM).filter(Objects::nonNull)
                .mapToDouble(BigDecimal::doubleValue).min().orElse(0);
        double maxElev = points.stream().map(ProfilePoint::getElevM).filter(Objects::nonNull)
                .mapToDouble(BigDecimal::doubleValue).max().orElse(0);
        for (ProfilePoint point : points) {
            ShareRoutePoint item = new ShareRoutePoint();
            item.setX(ratio(point.getCumDistanceM(), 0, maxDistance));
            double elev = point.getElevM() == null ? minElev : point.getElevM().doubleValue();
            item.setY(ratio(elev, minElev, maxElev));
            shape.add(item);
        }
        return shape;
    }

    private BigDecimal ratio(double value, double min, double max) {
        if (max <= min) {
            return BigDecimal.ZERO;
        }
        double scaled = (value - min) / (max - min) * 100;
        return BigDecimal.valueOf(Math.max(0, Math.min(100, scaled))).setScale(1, RoundingMode.HALF_UP);
    }

    private String currentNodeName(Context ctx) {
        Poi poi = ctx.pois().get(ctx.progress().getCurrentPoiId());
        return poi == null ? "最后一站" : poi.getName();
    }

    private String nodeCode(Context ctx, Long poiId) {
        if (poiId == null) {
            return "";
        }
        Poi poi = ctx.pois().get(poiId);
        return poi == null ? "" : poi.getNodeCode();
    }

    private List<String> splitCodes(String checkedCodes) {
        if (!StringUtils.hasText(checkedCodes)) {
            return List.of();
        }
        List<String> codes = new ArrayList<>();
        for (String code : checkedCodes.split(",")) {
            if (StringUtils.hasText(code)) {
                codes.add(code.trim());
            }
        }
        return codes;
    }

    private int nullToZero(Integer value) {
        return value == null ? 0 : value;
    }

    /** 结算上下文。 */
    private record Context(Plan plan, Progress progress, List<PlanLeg> legs, List<Long> chain,
            Map<Long, Poi> pois) {}
}
