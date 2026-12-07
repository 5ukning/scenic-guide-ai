package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.guide.dto.CheckinRequest;
import com.scenic.guide.modules.guide.dto.DataBar;
import com.scenic.guide.modules.guide.dto.GuidanceAction;
import com.scenic.guide.modules.guide.dto.GuidanceData;
import com.scenic.guide.modules.guide.dto.NodeCard;
import com.scenic.guide.modules.guide.dto.NoticeItem;
import com.scenic.guide.modules.guide.dto.ProgressData;
import com.scenic.guide.modules.guide.dto.ProgressUpdateRequest;
import com.scenic.guide.modules.guide.dto.RouteNodeItem;
import com.scenic.guide.modules.guide.dto.SplitContext;
import com.scenic.guide.modules.guide.entity.CheckinLog;
import com.scenic.guide.modules.guide.entity.Edge;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.PlanLeg;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Progress;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.CheckinLogMapper;
import com.scenic.guide.modules.guide.mapper.EdgeMapper;
import com.scenic.guide.modules.guide.mapper.PlanLegMapper;
import com.scenic.guide.modules.guide.mapper.PlanMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.ProgressMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * 行进进度（T-V2-08）：打卡推进、手动校正、数据条与路线条装配。
 *
 * <p>三条硬口径：</p>
 * <ul>
 *   <li><b>只前进</b>：打卡目标必须在当前计划的分段内且序号大于当前节点；手动校正的回退请求一律 400。
 *       支持跳点打卡（一次报到后面的节点，中间段一次性补齐），已走里程取其累计值，保证剩余里程单调递减。</li>
 *   <li><b>步数是约数</b>：默认按里程估算（台阶段 1700 步/km、平缓段 1300 步/km，混合与土路按两者插值），
 *       {@code stepsSource=ESTIMATE} 且 {@code approx=true}；用户手动输入微信运动数字后改记 {@code WECHAT} 并扣入园前基数。
 *       不返回卡路里。</li>
 *   <li><b>不给假精度</b>：海拔取当前节点 {@code poi.elev_m}，缺失就返回 null；已过节点的到达时刻暂用计划时刻
 *       （v2 不做逐点实际到达记录，成绩单的段实际耗时为「相邻两次打卡间隔」口径）。</li>
 * </ul>
 */
@Service
public class ProgressService {

    /** 台阶段每公里步数。 */
    private static final int STEPS_PER_KM_STEP = 1700;

    /** 平缓段（柏油/水泥）每公里步数。 */
    private static final int STEPS_PER_KM_PAVED = 1300;

    /** 混合路面：介于台阶与平缓之间（取中值，属估算口径）。 */
    private static final int STEPS_PER_KM_MIXED = 1500;

    /** 土路：接近台阶段（取台阶与混合之间，属估算口径）。 */
    private static final int STEPS_PER_KM_DIRT = 1600;

    private final ProgressMapper progressMapper;

    private final PlanMapper planMapper;

    private final PlanLegMapper planLegMapper;

    private final EdgeMapper edgeMapper;

    private final CheckinLogMapper checkinLogMapper;

    private final PoiMapper poiMapper;

    private final TripService tripService;

    private final GraphService graphService;

    private final DecisionService decisionService;

    private final RealtimeService realtimeService;

    private final SplitService splitService;

    public ProgressService(ProgressMapper progressMapper, PlanMapper planMapper, PlanLegMapper planLegMapper,
            EdgeMapper edgeMapper, CheckinLogMapper checkinLogMapper, PoiMapper poiMapper, TripService tripService,
            GraphService graphService, DecisionService decisionService, RealtimeService realtimeService,
            SplitService splitService) {
        this.progressMapper = progressMapper;
        this.planMapper = planMapper;
        this.planLegMapper = planLegMapper;
        this.edgeMapper = edgeMapper;
        this.checkinLogMapper = checkinLogMapper;
        this.poiMapper = poiMapper;
        this.tripService = tripService;
        this.graphService = graphService;
        this.decisionService = decisionService;
        this.realtimeService = realtimeService;
        this.splitService = splitService;
    }

    /** 节点打卡：推进到目标节点并返回节点卡数据。 */
    @Transactional
    public ProgressData checkin(Trip trip, CheckinRequest request) {
        if (!"ACTIVE".equals(trip.getState())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "行程已结束，无法继续打卡");
        }
        Plan plan = requirePlan(trip, request.getPlanId());
        Progress progress = requireProgress(trip, plan);
        List<PlanLeg> legs = legs(plan.getId());
        if (legs.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "当前计划没有分段，请重新选择方案");
        }
        List<Long> chain = chain(legs);
        Poi target = resolveTarget(request);
        int targetIndex = chain.indexOf(target.getId());
        if (targetIndex < 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "该节点不在当前路线上，请从路线条里选");
        }

        int currentIndex = Math.max(0, chain.indexOf(progress.getCurrentPoiId()));
        if (targetIndex <= currentIndex) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "只能向前打卡，该节点已经走过");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime segmentStart = progress.getWalkedM() != null && progress.getWalkedM() > 0
                ? progress.getUpdatedAt()
                : trip.getStartAt();

        progress.setWalkedM(distanceUpTo(legs, targetIndex));
        progress.setElapsedS(elapsedSeconds(trip, now));
        progress.setBaseSteps(progress.getBaseSteps() == null ? 0 : progress.getBaseSteps());
        progress.setSteps(estimatedSteps(legs, 0, targetIndex) + progress.getBaseSteps());
        progress.setStepsSource("ESTIMATE");
        progress.setCurrentPoiId(target.getId());
        progress.setCheckedCodes(joinCodes(chain, targetIndex));
        progress.setUpdatedAt(now);
        progressMapper.updateById(progress);
        writeLog(trip, plan, target, "CHECKIN", now);

        ProgressData data = progressData(plan, progress);
        data.setNodeCard(nodeCard(target, legs, currentIndex, targetIndex, segmentStart, now));
        // 落到枢纽白名单才弹决策卡，返回即计一次（同一行程最多 3 张）
        data.setDecisionCard(decisionService.offerOnCheckin(trip, plan, progress, target));
        return data;
    }

    /** 手动校正：只接受前进的里程；步数为绝对值（含入园前基数）。 */
    @Transactional
    public ProgressData update(Trip trip, ProgressUpdateRequest request) {
        Plan plan = requirePlan(trip, request.getPlanId());
        Progress progress = requireProgress(trip, plan);
        List<PlanLeg> legs = legs(plan.getId());
        LocalDateTime now = LocalDateTime.now();

        int currentWalked = progress.getWalkedM() == null ? 0 : progress.getWalkedM();
        if (request.getWalkedM() != null) {
            if (request.getWalkedM() < currentWalked) {
                throw new BusinessException(ErrorCode.PARAM_ERROR, "仅支持前进校正，请填写不小于当前的里程");
            }
            progress.setWalkedM(request.getWalkedM());
            advanceByDistance(trip, plan, progress, legs, request.getWalkedM(), now);
        }
        if (request.getSteps() != null) {
            int base = progress.getBaseSteps() == null ? 0 : progress.getBaseSteps();
            progress.setSteps(Math.max(0, request.getSteps() - base));
            progress.setStepsSource("WECHAT");
        }
        progress.setElapsedS(elapsedSeconds(trip, now));
        progress.setUpdatedAt(now);
        progressMapper.updateById(progress);
        return progressData(plan, progress);
    }

    /** 行进主屏：数据条 + 路线条 + 操作态 + 是否仍可下撤。 */
    public GuidanceData guidance(Trip trip, Long planId) {
        Plan plan = requirePlan(trip, planId);
        Progress progress = requireProgress(trip, plan);
        List<PlanLeg> legs = legs(plan.getId());
        List<Long> chain = chain(legs);
        int currentIndex = Math.max(0, chain.indexOf(progress.getCurrentPoiId()));
        Map<Long, Poi> pois = graphService.pois();

        GuidanceData data = new GuidanceData();
        data.setTripId(trip.getId());
        data.setPlanId(plan.getId());
        data.setDataBar(dataBar(trip, progress, plan, legs, chain, currentIndex, pois));

        List<String> checked = splitCodes(progress.getCheckedCodes());
        List<RouteNodeItem> nodes = new ArrayList<>();
        int cumulative = 0;
        for (int i = 0; i < chain.size(); i++) {
            if (i > 0) {
                cumulative += nullToZero(legs.get(i - 1).getDistanceM());
            }
            Poi poi = pois.get(chain.get(i));
            if (poi == null) {
                continue;
            }
            RouteNodeItem item = new RouteNodeItem();
            item.setNodeCode(poi.getNodeCode());
            item.setName(poi.getName());
            item.setElevM(poi.getElevM());
            item.setDistanceFromStartM(cumulative);
            if (i == currentIndex) {
                item.setStatus("CURRENT");
            } else if (i < currentIndex && checked.contains(poi.getNodeCode())) {
                item.setStatus("DONE");
            } else {
                item.setStatus("FUTURE");
            }
            if (i > 0) {
                item.setArriveAt(legs.get(i - 1).getArriveAt());
            } else {
                item.setArriveAt(plan.getPlannedStartAt());
            }
            nodes.add(item);
        }
        data.setNodes(nodes);
        data.setActions(actions(chain.size(), currentIndex));
        data.setRetreatAvailable(retreatAvailable(trip, chain.get(currentIndex)));
        // 提示条不参与任何计算，只供顶部展示；封闭已在路网装配时生效（相关方案自然置灰）
        List<NoticeItem> notices = new ArrayList<>(realtimeService.notices(trip, plan));
        SplitContext split = splitService.context(plan, progress);
        data.setSplit(split);
        if (split != null && split.getReminders() != null) {
            notices.addAll(split.getReminders());
        }
        data.setNotices(notices);
        return data;
    }

    // ---------- 内部逻辑 ----------

    private DataBar dataBar(Trip trip, Progress progress, Plan plan, List<PlanLeg> legs, List<Long> chain,
            int currentIndex, Map<Long, Poi> pois) {
        LocalDateTime now = LocalDateTime.now();
        int walked = progress.getWalkedM() == null ? 0 : progress.getWalkedM();
        int total = plan.getTotalDistanceM() == null ? 0 : plan.getTotalDistanceM();

        DataBar bar = new DataBar();
        bar.setWalkedM(walked);
        bar.setElapsedS(elapsedSeconds(trip, now));
        boolean estimated = !"WECHAT".equals(progress.getStepsSource()) && !"SENSOR".equals(progress.getStepsSource());
        bar.setSteps(estimated
                ? estimatedSteps(legs, 0, currentIndex) + nullToZero(progress.getBaseSteps())
                : nullToZero(progress.getSteps()));
        bar.setStepsSource(estimated ? "ESTIMATE" : progress.getStepsSource());
        bar.setApprox(estimated);
        Poi current = pois.get(chain.get(currentIndex));
        bar.setCurrentElevM(current == null ? null : current.getElevM());
        bar.setTotalAscentM(ascentUpTo(legs, currentIndex));
        bar.setRemainingM(Math.max(0, total - walked));
        bar.setRemainingMin(remainingMinutes(legs, currentIndex));
        return bar;
    }

    /** 可用操作；未实现的动作返回 enabled=false 并带原因，前端置灰而不是隐藏。 */
    private List<GuidanceAction> actions(int nodeCount, int currentIndex) {
        List<GuidanceAction> actions = new ArrayList<>();
        boolean canCheckin = currentIndex < nodeCount - 1;
        actions.add(action("CHECKIN", "我到了", canCheckin, canCheckin ? null : "已到终点，可以结束行程"));
        actions.add(action("CHANGE", "改路线", true, null));
        actions.add(action("FINISH", "结束行程", true, null));
        actions.add(action("HELP", "求助", true, null));
        return actions;
    }

    private GuidanceAction action(String action, String label, boolean enabled, String reason) {
        GuidanceAction item = new GuidanceAction();
        item.setAction(action);
        item.setLabel(label);
        item.setEnabled(enabled);
        item.setReason(reason);
        return item;
    }

    /** (19:00 − 现在) ≥ 到出口的返程耗时 + 30min 安全余量。 */
    private boolean retreatAvailable(Trip trip, Long currentNodeId) {
        LocalDateTime closing = LocalDateTime.now().toLocalDate().atTime(GraphService.CLOSING_TIME);
        long remainMin = Duration.between(LocalDateTime.now(), closing).toMinutes();
        if (remainMin <= 0) {
            return false;
        }
        Optional<GraphService.Path> back = graphService.shortestPath(currentNodeId, trip.getEntryPoiId());
        if (back.isEmpty()) {
            return false;
        }
        int need = graphService.returnDurationMin(back.get()) + GraphService.SAFETY_MARGIN_MIN;
        return remainMin >= need;
    }

    private NodeCard nodeCard(Poi target, List<PlanLeg> legs, int fromIndex, int toIndex,
            LocalDateTime segmentStart, LocalDateTime now) {
        NodeCard card = new NodeCard();
        card.setNodeCode(target.getNodeCode());
        card.setName(target.getName());
        card.setElevM(target.getElevM());
        card.setNoteLine(target.getNoteLine());
        card.setNotePara(target.getNotePara());
        card.setNoteDeep(target.getNoteDeep());
        int planned = 0;
        for (int i = fromIndex; i < toIndex; i++) {
            planned += nullToZero(legs.get(i).getDurationMin());
        }
        card.setPlannedSegmentMin(planned);
        long actual = Duration.between(segmentStart, now).toMinutes();
        card.setActualSegmentMin((int) Math.max(0, actual));
        return card;
    }

    private ProgressData progressData(Plan plan, Progress progress) {
        Map<Long, Poi> pois = graphService.pois();
        ProgressData data = new ProgressData();
        data.setPlanId(plan.getId());
        data.setCurrentPoiId(progress.getCurrentPoiId());
        Poi current = pois.get(progress.getCurrentPoiId());
        if (current != null) {
            data.setCurrentNodeCode(current.getNodeCode());
            data.setCurrentNodeName(current.getName());
        }
        data.setCheckedCodes(splitCodes(progress.getCheckedCodes()));
        data.setWalkedM(nullToZero(progress.getWalkedM()));
        data.setElapsedS(nullToZero(progress.getElapsedS()));
        data.setSteps(nullToZero(progress.getSteps()));
        data.setStepsSource(progress.getStepsSource());
        data.setUpdatedAt(progress.getUpdatedAt());
        return data;
    }

    /** 校正里程后把当前节点推到「累计里程不超过该值的最远节点」，只前进不后退。 */
    private void advanceByDistance(Trip trip, Plan plan, Progress progress, List<PlanLeg> legs, int walkedM,
            LocalDateTime now) {
        List<Long> chain = chain(legs);
        int cumulative = 0;
        int index = 0;
        for (int i = 1; i < chain.size(); i++) {
            cumulative += nullToZero(legs.get(i - 1).getDistanceM());
            if (cumulative <= walkedM) {
                index = i;
            } else {
                break;
            }
        }
        if (index > chain.indexOf(progress.getCurrentPoiId())) {
            progress.setCurrentPoiId(chain.get(index));
            progress.setCheckedCodes(joinCodes(chain, index));
            Poi arrived = graphService.pois().get(chain.get(index));
            if (arrived != null) {
                writeLog(trip, plan, arrived, "ADJUST", now);
            }
        }
    }

    /** 记一条到达日志：成绩单的逐段实际用时靠它，跳过的中间节点不记（记为 0 分钟等于编数据）。 */
    private void writeLog(Trip trip, Plan plan, Poi poi, String source, LocalDateTime at) {
        CheckinLog log = new CheckinLog();
        log.setTripId(trip == null ? null : trip.getId());
        log.setPlanId(plan == null ? null : plan.getId());
        log.setPoiId(poi.getId());
        log.setNodeCode(poi.getNodeCode());
        log.setSource(source);
        log.setCheckedAt(at);
        checkinLogMapper.insert(log);
    }

    private Plan requirePlan(Trip trip, Long planId) {
        Plan plan = planId == null
                ? tripService.activePlan(trip.getId())
                : planMapper.selectById(planId);
        if (plan == null || !plan.getTripId().equals(trip.getId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "计划不存在，请先生成方案");
        }
        return plan;
    }

    private Progress requireProgress(Trip trip, Plan plan) {
        Progress progress = progressMapper.selectOne(new LambdaQueryWrapper<Progress>()
                .eq(Progress::getPlanId, plan.getId())
                .last("LIMIT 1"));
        if (progress == null || !progress.getTripId().equals(trip.getId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "该计划还没有进度记录");
        }
        return progress;
    }

    private Poi resolveTarget(CheckinRequest request) {
        if (request.getPoiId() != null) {
            Poi poi = poiMapper.selectById(request.getPoiId());
            if (poi == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "节点不存在");
            }
            return poi;
        }
        if (StringUtils.hasText(request.getNodeCode())) {
            Poi poi = poiMapper.selectOne(new LambdaQueryWrapper<Poi>()
                    .eq(Poi::getNodeCode, request.getNodeCode())
                    .last("LIMIT 1"));
            if (poi == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "节点不存在");
            }
            return poi;
        }
        throw new BusinessException(ErrorCode.PARAM_ERROR, "请提供 poiId 或 nodeCode");
    }

    private List<PlanLeg> legs(Long planId) {
        return planLegMapper.selectList(new LambdaQueryWrapper<PlanLeg>()
                .eq(PlanLeg::getPlanId, planId)
                .orderByAsc(PlanLeg::getSeq));
    }

    /** 路线条节点链：首段起点 + 每段终点。 */
    private List<Long> chain(List<PlanLeg> legs) {
        List<Long> ids = new ArrayList<>();
        if (legs.isEmpty()) {
            return ids;
        }
        ids.add(legs.get(0).getFromPoiId());
        for (PlanLeg leg : legs) {
            ids.add(leg.getToPoiId());
        }
        return ids;
    }

    private int distanceUpTo(List<PlanLeg> legs, int index) {
        int distance = 0;
        for (int i = 0; i < index; i++) {
            distance += nullToZero(legs.get(i).getDistanceM());
        }
        return distance;
    }

    private int ascentUpTo(List<PlanLeg> legs, int index) {
        int ascent = 0;
        for (int i = 0; i < index; i++) {
            ascent += nullToZero(legs.get(i).getAscentM());
        }
        return ascent;
    }

    private int remainingMinutes(List<PlanLeg> legs, int index) {
        int minutes = 0;
        for (int i = index; i < legs.size(); i++) {
            minutes += nullToZero(legs.get(i).getDurationMin());
        }
        return minutes;
    }

    /** 按分段路面加权估算步数：距离(米) × 每公里步数 / 1000。 */
    private int estimatedSteps(List<PlanLeg> legs, int fromIndex, int toIndex) {
        Map<Long, String> surfaces = surfaces(legs);
        double steps = 0;
        for (int i = fromIndex; i < toIndex; i++) {
            PlanLeg leg = legs.get(i);
            String surface = surfaces.getOrDefault(leg.getEdgeId(), "MIXED");
            steps += (double) nullToZero(leg.getDistanceM()) * stepsPerKm(surface) / 1000;
        }
        return (int) Math.round(steps);
    }

    /** 路段 id → 路面类型；plan_leg 不落 surface，一次批量查回来。 */
    private Map<Long, String> surfaces(List<PlanLeg> legs) {
        List<Long> edgeIds = legs.stream().map(PlanLeg::getEdgeId).filter(Objects::nonNull)
                .distinct().toList();
        Map<Long, String> surfaces = new HashMap<>();
        if (edgeIds.isEmpty()) {
            return surfaces;
        }
        for (Edge edge : edgeMapper.selectBatchIds(edgeIds)) {
            surfaces.put(edge.getId(), StringUtils.hasText(edge.getSurface()) ? edge.getSurface() : "MIXED");
        }
        return surfaces;
    }

    private int stepsPerKm(String surface) {
        return switch (surface) {
            case "STEP" -> STEPS_PER_KM_STEP;
            case "PAVED" -> STEPS_PER_KM_PAVED;
            case "DIRT" -> STEPS_PER_KM_DIRT;
            default -> STEPS_PER_KM_MIXED;
        };
    }

    private int elapsedSeconds(Trip trip, LocalDateTime now) {
        if (trip.getStartAt() == null) {
            return 0;
        }
        long seconds = Duration.between(trip.getStartAt(), now).getSeconds();
        return (int) Math.max(0, seconds);
    }

    private String joinCodes(List<Long> chain, int index) {
        Map<Long, Poi> pois = graphService.pois();
        List<String> codes = new ArrayList<>();
        for (int i = 0; i <= index && i < chain.size(); i++) {
            Poi poi = pois.get(chain.get(i));
            if (poi != null) {
                codes.add(poi.getNodeCode());
            }
        }
        return String.join(",", codes);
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
}
