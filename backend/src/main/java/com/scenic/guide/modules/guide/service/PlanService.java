package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.guide.dto.NodeBrief;
import com.scenic.guide.modules.guide.dto.PlanChangePreview;
import com.scenic.guide.modules.guide.dto.PlanChangeRequest;
import com.scenic.guide.modules.guide.dto.PlanChangeResult;
import com.scenic.guide.modules.guide.dto.PlanCreateRequest;
import com.scenic.guide.modules.guide.dto.PlanDiff;
import com.scenic.guide.modules.guide.dto.PlanDetail;
import com.scenic.guide.modules.guide.dto.PlanLegItem;
import com.scenic.guide.modules.guide.dto.PlanOption;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.PlanLeg;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Progress;
import com.scenic.guide.modules.guide.entity.RealtimeStatus;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.PlanLegMapper;
import com.scenic.guide.modules.guide.mapper.PlanMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.ProgressMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * 方案生成与计划落库（T-V2-05）。
 *
 * <p>方案口径：SUMMIT 登大梧桐顶（P1）、HALF 半程折返（H3 好汉坡广场，不可达时退到 P4 小梧桐）、
 * LEISURE 恩上休闲线（Y7，仅 X1 恩上入口或 E5 碧桐道侧线可达时出卡）。</p>
 *
 * <p>不可通行不隐藏：`available=false` + `reason`，前端置灰，符合功能文档 F2 规则 1 与验收标准 6。</p>
 */
@Service
public class PlanService {

    /** 方案键 → 默认目标节点编号。 */
    private static final Map<String, String> DEFAULT_TARGET_CODE = Map.of(
            "SUMMIT", "P1",
            "HALF", "H3",
            "LEISURE", "Y7");

    /** 相邻两段里程小于该值时视为同一"关键节点"去重（米）。 */
    private static final int KEY_NODE_MERGE_M = 600;

    private static final int KEY_NODE_LIMIT = 5;

    /** 方案卡"关键节点"只取这类节点，避免把每个途经点都列出来。 */
    private static final Set<String> SIGNIFICANT_TYPES = Set.of("入口", "枢纽", "山峰", "观景点", "观景", "岔口", "地标");

    private final PlanMapper planMapper;

    private final PlanLegMapper planLegMapper;

    private final ProgressMapper progressMapper;

    private final PoiMapper poiMapper;

    private final GraphService graphService;

    private final TripService tripService;

    public PlanService(PlanMapper planMapper, PlanLegMapper planLegMapper, ProgressMapper progressMapper,
            PoiMapper poiMapper, GraphService graphService, TripService tripService) {
        this.planMapper = planMapper;
        this.planLegMapper = planLegMapper;
        this.progressMapper = progressMapper;
        this.poiMapper = poiMapper;
        this.graphService = graphService;
        this.tripService = tripService;
    }

    /**
     * 方案卡列表（F2）：登顶必出；半程按「真能少走路」的规则挑目标；休闲线只对恩上/碧桐道开放。
     */
    public List<PlanOption> options(Trip trip) {
        Poi entry = requirePoi(trip.getEntryPoiId());
        List<PlanOption> options = new ArrayList<>();
        PlanOption summit = buildOption(entry, "SUMMIT", "登顶·大梧桐", findPoiByCode("P1").orElse(null));
        options.add(summit);
        PlanOption half = buildHalfOption(entry, summit);
        if (half != null) {
            options.add(half);
        }
        if (Set.of("X1", "E5").contains(entry.getNodeCode())) {
            options.add(buildOption(entry, "LEISURE", "轻松看景·恩上", findPoiByCode("Y7").orElse(null)));
        }
        return options;
    }

    /**
     * 半程方案：优先选比登顶更省时的枢纽（好汉坡广场 / 小梧桐）；
     * 都不省时（如秀桐道这类直达线）就取登顶路上 30%–80% 里程处最后一个枢纽/观景点，
     * 保证「半程」名副其实；实在没有就不出这张卡。
     */
    private PlanOption buildHalfOption(Poi entry, PlanOption summit) {
        if (!Boolean.TRUE.equals(summit.getAvailable())) {
            return buildOption(entry, "HALF", "半程折返", findPoiByCode("H3").orElse(null));
        }
        int summitDuration = summit.getTotalDurationMin();
        Poi best = null;
        int bestDuration = Integer.MAX_VALUE;
        for (String code : List.of("H3", "P4")) {
            Optional<Poi> candidate = findPoiByCode(code);
            if (candidate.isEmpty()) {
                continue;
            }
            Optional<GraphService.Path> path = graphService.shortestPath(entry.getId(), candidate.get().getId());
            if (path.isEmpty() || path.get().isEmpty()) {
                continue;
            }
            int duration = path.get().durationMin();
            if (duration < summitDuration * 0.95 && duration < bestDuration) {
                best = candidate.get();
                bestDuration = duration;
            }
        }
        if (best == null) {
            best = midPointTarget(entry);
        }
        if (best == null) {
            return null;
        }
        return buildOption(entry, "HALF", "半程·" + best.getName() + "折返", best);
    }

    /** 登顶路上取 30%–80% 区间内最远的枢纽/观景点/山峰，作为"半程"目标。 */
    private Poi midPointTarget(Poi entry) {
        Optional<Poi> summit = findPoiByCode("P1");
        if (summit.isEmpty()) {
            return null;
        }
        Optional<GraphService.Path> path = graphService.shortestPath(entry.getId(), summit.get().getId());
        if (path.isEmpty() || path.get().isEmpty()) {
            return null;
        }
        Map<Long, Poi> pois = graphService.pois();
        List<Long> ids = path.get().nodeIds();
        int total = path.get().durationMin();
        int cumulative = 0;
        Poi picked = null;
        int pickedCumulative = -1;
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                cumulative += path.get().arcs().get(i - 1).durationMin();
            }
            if (i == 0 || i == ids.size() - 1) {
                continue;
            }
            Poi poi = pois.get(ids.get(i));
            if (poi == null || !SIGNIFICANT_TYPES.contains(poi.getType())) {
                continue;
            }
            double ratio = total == 0 ? 0 : (double) cumulative / total;
            if (ratio >= 0.3 && ratio <= 0.8 && cumulative > pickedCumulative) {
                picked = poi;
                pickedCumulative = cumulative;
            }
        }
        return picked;
    }

    /** 生成计划 v1：写入 plan + plan_leg + 初始 progress。 */
    @Transactional
    public PlanDetail create(Trip trip, PlanCreateRequest request) {
        if (!"ACTIVE".equals(trip.getState())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "行程已结束，无法再生成计划");
        }
        String optionKey = StringUtils.hasText(request.getOptionKey()) ? request.getOptionKey() : "";
        if (!DEFAULT_TARGET_CODE.containsKey(optionKey)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "方案键不正确，仅支持 SUMMIT/HALF/LEISURE");
        }
        Plan existing = planMapper.selectOne(new LambdaQueryWrapper<Plan>()
                .eq(Plan::getTripId, trip.getId())
                .eq(Plan::getStatus, "ACTIVE")
                .last("LIMIT 1"));
        if (existing != null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "已有进行中的计划，请先变更或结束行程");
        }

        Poi entry = requirePoi(trip.getEntryPoiId());
        Poi target = request.getTargetId() != null
                ? requirePoi(request.getTargetId())
                : requirePoiByCode(DEFAULT_TARGET_CODE.get(optionKey));
        GraphService.Path path = graphService.shortestPath(entry.getId(), target.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.PARAM_ERROR, "该方案当前不可通行，请换一个方案"));

        LocalDateTime now = LocalDateTime.now();
        Plan plan = new Plan();
        plan.setTripId(trip.getId());
        plan.setVersion(nextVersion(trip.getId()));
        plan.setBasedOnId(null);
        plan.setBranchPoiId(null);
        plan.setTargetPoiId(target.getId());
        plan.setExitPoiId(request.getExitId());
        plan.setName(resolveName(optionKey, target));
        plan.setReason("USER");
        plan.setStatus("ACTIVE");
        plan.setTotalDistanceM(path.distanceM());
        plan.setTotalAscentM(path.ascentM());
        plan.setTotalDurationMin(path.durationMin());
        plan.setPlannedStartAt(now);
        plan.setEtaAt(now.plusMinutes(path.durationMin()));
        plan.setLatestRetreatAt(graphService.latestRetreatAt(path, now));
        plan.setCreatedAt(now);
        planMapper.insert(plan);

        insertLegs(plan, path, now);
        insertProgress(trip, plan, entry);
        return detail(plan.getId(), trip);
    }

    /** 计划详情；不在该行程下则 404。 */
    public PlanDetail detail(Long planId, Trip trip) {
        Plan plan = planMapper.selectById(planId);
        if (plan == null || !plan.getTripId().equals(trip.getId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "计划不存在");
        }
        return toDetail(plan, legs(plan.getId()));
    }

    /** 组装计划详情：预览态传入未落库的 plan / legs，此时 planId 为 null。 */
    private PlanDetail toDetail(Plan plan, List<PlanLeg> legs) {
        PlanDetail detail = new PlanDetail();
        Map<Long, Poi> pois = graphService.pois();
        detail.setPlanId(plan.getId());
        detail.setTripId(plan.getTripId());
        detail.setVersion(plan.getVersion());
        detail.setStatus(plan.getStatus());
        detail.setName(plan.getName());
        detail.setReason(plan.getReason());
        detail.setTargetId(plan.getTargetPoiId());
        detail.setExitId(plan.getExitPoiId());
        detail.setBranchPoiId(plan.getBranchPoiId());
        detail.setBasedOnId(plan.getBasedOnId());
        detail.setGroupTag(plan.getGroupTag());
        detail.setMeetPoiId(plan.getMeetPoiId());
        detail.setMeetAt(plan.getMeetAt());
        detail.setTotalDistanceM(plan.getTotalDistanceM());
        detail.setTotalAscentM(plan.getTotalAscentM());
        detail.setTotalDurationMin(plan.getTotalDurationMin());
        detail.setPlannedStartAt(plan.getPlannedStartAt());
        detail.setEtaAt(plan.getEtaAt());
        detail.setLatestRetreatAt(plan.getLatestRetreatAt());
        detail.setLegs(legs.stream().map(leg -> toLegItem(leg, pois)).toList());
        return detail;
    }

    /**
     * 变更路线（F5）：不修改旧版本，派生新版本；旧版本置 SUPERSEDED。
     *
     * <p>新计划的分段 = 已走段（原样搬过来，保证总里程不清零）+ 从当前节点到新目标的新段。
     * 入口不可变更：请求里的 targetId / exitId 只影响后半程。</p>
     */
    @Transactional
    public PlanChangeResult change(Trip trip, Long planId, PlanChangeRequest request) {
        ChangeDraft draft = draft(trip, planId, request);
        Plan old = draft.old();
        Plan fresh = draft.plan();
        planMapper.insert(fresh);
        for (PlanLeg leg : draft.legs()) {
            leg.setPlanId(fresh.getId());
            planLegMapper.insert(leg);
        }

        old.setStatus("SUPERSEDED");
        planMapper.updateById(old);

        copyProgress(old, fresh, draft.progress());
        if (!"SPLIT".equals(draft.reason())) {
            trip.setChangeCount((trip.getChangeCount() == null ? 0 : trip.getChangeCount()) + 1);
        }
        tripService.touch(trip);

        PlanChangeResult result = new PlanChangeResult();
        result.setPlan(detail(fresh.getId(), trip));
        result.setDiff(compare(old.getId(), fresh.getId()));
        return result;
    }

    /**
     * 变更预览（V-15 变更确认页）：与 change 走同一套推导，但**一行都不落库**。
     *
     * <p>确认页要先给用户看清“改完变成什么样”再让他点确认，
     * 所以返回的 plan.planId 为 null；diff.toPlanId 也为 null。</p>
     */
    public PlanChangePreview previewChange(Trip trip, Long planId, PlanChangeRequest request) {
        ChangeDraft draft = draft(trip, planId, request);
        PlanChangePreview preview = new PlanChangePreview();
        preview.setPlan(toDetail(draft.plan(), draft.legs()));
        preview.setDiff(compare(draft.old(), legs(draft.old().getId()), draft.plan(), draft.legs()));
        return preview;
    }

    /**
     * 推导候选计划（不落库）：已走段原样搬过来 + 从当前节点到新目标的新段。
     *
     * <p>change 与 previewChange 共用，保证“看到的”和“确认后的”完全一致。</p>
     */
    private ChangeDraft draft(Trip trip, Long planId, PlanChangeRequest request) {
        if (!"ACTIVE".equals(trip.getState())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "行程已结束，无法变更路线");
        }
        Plan old = requirePlanOfTrip(planId, trip);
        if (!"ACTIVE".equals(old.getStatus())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "只能变更当前生效的计划");
        }
        String reason = normalizeReason(request.getReason());
        Progress progress = progressOf(old);
        Long currentId = request.getBranchPoiId() != null ? request.getBranchPoiId() : progress.getCurrentPoiId();

        Long targetId = request.getTargetId() != null ? request.getTargetId() : old.getTargetPoiId();
        if (targetId.equals(currentId)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "新目标就是当前所在节点，换个目标再试");
        }
        Poi target = requirePoi(targetId);
        GraphService.Path path = graphService.shortestPath(currentId, targetId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PARAM_ERROR, "改到该目标当前不可通行"));

        List<PlanLeg> oldLegs = legs(old.getId());
        List<Long> chain = chain(oldLegs);
        int currentIndex = Math.max(0, chain.indexOf(currentId));
        List<PlanLeg> walked = oldLegs.subList(0, Math.min(currentIndex, oldLegs.size()));

        LocalDateTime now = LocalDateTime.now();
        int walkedDistance = walked.stream().mapToInt(leg -> nullToZero(leg.getDistanceM())).sum();
        int walkedAscent = walked.stream().mapToInt(leg -> nullToZero(leg.getAscentM())).sum();
        int walkedDuration = walked.stream().mapToInt(leg -> nullToZero(leg.getDurationMin())).sum();

        Plan fresh = new Plan();
        fresh.setTripId(trip.getId());
        fresh.setVersion(nextVersion(trip.getId()));
        fresh.setBasedOnId(old.getId());
        fresh.setBranchPoiId(currentId);
        fresh.setTargetPoiId(targetId);
        fresh.setExitPoiId(request.getExitId() != null ? request.getExitId() : old.getExitPoiId());
        fresh.setName(targetId.equals(old.getTargetPoiId()) ? old.getName() : "改道·" + target.getName());
        fresh.setReason(reason);
        fresh.setStatus("ACTIVE");
        fresh.setTotalDistanceM(walkedDistance + path.distanceM());
        fresh.setTotalAscentM(walkedAscent + path.ascentM());
        fresh.setTotalDurationMin(walkedDuration + path.durationMin());
        fresh.setPlannedStartAt(now);
        fresh.setEtaAt(now.plusMinutes(path.durationMin()));
        fresh.setLatestRetreatAt(graphService.latestRetreatAt(path, now));
        fresh.setCreatedAt(now);

        List<PlanLeg> legs = new ArrayList<>();
        int seq = 1;
        for (PlanLeg leg : walked) {
            legs.add(cloneLeg(leg, seq++, leg.getArriveAt()));
        }
        int cumulative = 0;
        for (GraphService.Arc arc : path.arcs()) {
            PlanLeg leg = new PlanLeg();
            leg.setSeq(seq++);
            leg.setFromPoiId(arc.fromId());
            leg.setToPoiId(arc.toId());
            leg.setEdgeId(arc.edgeId());
            leg.setDistanceM(arc.distanceM());
            leg.setAscentM(arc.ascentM());
            leg.setDurationMin(arc.durationMin());
            cumulative += arc.durationMin();
            leg.setArriveAt(now.plusMinutes(cumulative));
            legs.add(leg);
        }
        return new ChangeDraft(old, fresh, legs, progress, reason);
    }

    /** 差异摘要：不传 againstId 时与 based_on_id 比较。 */
    public PlanDiff diff(Trip trip, Long planId, Long againstId) {
        Plan plan = requirePlanOfTrip(planId, trip);
        Long fromId = againstId != null ? againstId : plan.getBasedOnId();
        if (fromId == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "这个版本没有可对照的上一版");
        }
        requirePlanOfTrip(fromId, trip);
        return compare(fromId, planId);
    }

    /** 恢复旧版本：派生新版本（reason=RESTORE），不复活旧记录。 */
    @Transactional
    public PlanDetail restore(Trip trip, Long planId) {
        if (!"ACTIVE".equals(trip.getState())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "行程已结束，无法恢复计划");
        }
        Plan source = requirePlanOfTrip(planId, trip);
        Plan active = tripService.activePlan(trip.getId());
        if (active != null && active.getId().equals(source.getId())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "这就是当前生效的版本，无需恢复");
        }
        List<PlanLeg> sourceLegs = legs(source.getId());

        LocalDateTime now = LocalDateTime.now();
        Plan fresh = new Plan();
        fresh.setTripId(trip.getId());
        fresh.setVersion(nextVersion(trip.getId()));
        fresh.setBasedOnId(source.getId());
        fresh.setBranchPoiId(source.getBranchPoiId());
        fresh.setTargetPoiId(source.getTargetPoiId());
        fresh.setExitPoiId(source.getExitPoiId());
        fresh.setName(source.getName());
        fresh.setReason("RESTORE");
        fresh.setStatus("ACTIVE");
        fresh.setTotalDistanceM(source.getTotalDistanceM());
        fresh.setTotalAscentM(source.getTotalAscentM());
        fresh.setTotalDurationMin(source.getTotalDurationMin());
        fresh.setPlannedStartAt(now);
        fresh.setEtaAt(now.plusMinutes(nullToZero(source.getTotalDurationMin())));
        fresh.setLatestRetreatAt(source.getLatestRetreatAt());
        fresh.setCreatedAt(now);
        planMapper.insert(fresh);

        copyLegs(source.getId(), fresh.getId(), sourceLegs);

        if (active != null) {
            active.setStatus("SUPERSEDED");
            planMapper.updateById(active);
        }
        Progress current = active == null ? progressOf(source) : progressOf(active);
        copyProgress(active == null ? source : active, fresh, current);
        tripService.touch(trip);
        return detail(fresh.getId(), trip);
    }

    // ---------- 内部逻辑 ----------

    private PlanOption buildOption(Poi entry, String optionKey, String name, Poi target) {
        PlanOption option = new PlanOption();
        option.setOptionKey(optionKey);
        option.setName(name);
        option.setSuitable(List.of());
        option.setKeyNodes(List.of());
        option.setRisks(List.of());
        option.setTotalDistanceM(0);
        option.setTotalAscentM(0);
        option.setTotalDurationMin(0);

        if (target == null) {
            option.setAvailable(false);
            option.setReason("目标节点暂未收录");
            option.setLatestRetreatAt(closingMinusMargin());
            return option;
        }
        option.setTargetId(target.getId());

        Optional<GraphService.Path> path = graphService.shortestPath(entry.getId(), target.getId());
        if (path.isEmpty() || path.get().isEmpty()) {
            option.setAvailable(false);
            option.setReason(unavailableReason());
            option.setLatestRetreatAt(closingMinusMargin());
            return option;
        }

        GraphService.Path p = path.get();
        option.setAvailable(true);
        option.setTotalDistanceM(p.distanceM());
        option.setTotalAscentM(p.ascentM());
        option.setTotalDurationMin(p.durationMin());
        option.setKeyNodes(keyNodes(p));
        option.setSuitable(suitable(p));
        option.setRisks(risks(p));
        option.setLatestRetreatAt(graphService.latestRetreatAt(p, LocalDateTime.now()));
        option.setExitId(null);
        return option;
    }

    /**
     * 置灰原因（T-V2-26 验收发现的问题修复）。
     *
     * <p>原实现直接返回第一条生效封闭的标题，与「这条方案为什么不可达」无关：
     * 实测关闭梧桐山北路时，两个北路方案被写成「泰山涧步道封闭」，属于错误归因。
     * 现在按可判定性分三档：只有一条封闭且路线不可达 → 直报该条；多条封闭 → 列出全部并说明
     * 受其影响（不硬指某一条）；没有封闭记录 → 只说不通，请现场咨询。</p>
     */
    private String unavailableReason() {
        List<RealtimeStatus> closed = graphService.activeClosures().stream()
                .filter(status -> "CLOSED".equals(status.getStatus()))
                .filter(status -> StringUtils.hasText(status.getTitle()))
                .toList();
        if (closed.isEmpty()) {
            return "该入口暂无可行路线，可到现场咨询工作人员";
        }
        if (closed.size() == 1) {
            return closed.get(0).getTitle();
        }
        return "受生效封闭影响，暂无可行路线：" + closed.stream()
                .map(RealtimeStatus::getTitle)
                .collect(java.util.stream.Collectors.joining("、"));
    }

    private LocalDateTime closingMinusMargin() {
        return LocalDateTime.now().toLocalDate().atTime(GraphService.CLOSING_TIME)
                .minusMinutes(GraphService.SAFETY_MARGIN_MIN);
    }

    private List<String> keyNodes(GraphService.Path path) {
        Map<Long, Poi> pois = graphService.pois();
        List<Long> ids = path.nodeIds();
        List<String> names = new ArrayList<>();
        int accumulated = 0;
        for (int i = 0; i < ids.size(); i++) {
            // 累加进入当前节点的这一段里程，判断与上一个关键节点是否够远
            if (i > 0) {
                accumulated += path.arcs().get(i - 1).distanceM();
            }
            Poi poi = pois.get(ids.get(i));
            if (poi == null) {
                continue;
            }
            boolean isStart = i == 0;
            boolean isEnd = i == ids.size() - 1;
            boolean significant = SIGNIFICANT_TYPES.contains(poi.getType());
            if (isStart || isEnd || (significant && accumulated >= KEY_NODE_MERGE_M)) {
                if (names.isEmpty() || !names.get(names.size() - 1).equals(poi.getName())) {
                    names.add(poi.getName());
                }
                accumulated = 0;
            }
            if (names.size() >= KEY_NODE_LIMIT) {
                break;
            }
        }
        return names;
    }

    private List<String> suitable(GraphService.Path path) {
        int maxDifficulty = path.arcs().stream().mapToInt(GraphService.Arc::difficulty).max().orElse(1);
        boolean allPaved = path.arcs().stream().allMatch(arc -> "PAVED".equals(arc.surface()));
        List<String> suitable = new ArrayList<>();
        if (allPaved && maxDifficulty <= 3) {
            suitable.add("长者");
            suitable.add("幼童");
        } else if (maxDifficulty <= 3) {
            suitable.add("长者");
        }
        if (maxDifficulty >= 5 || path.ascentM() >= 600) {
            suitable.add("挑战");
        }
        suitable.add("体能尚可");
        return suitable;
    }

    private List<String> risks(GraphService.Path path) {
        List<String> risks = new ArrayList<>();
        if (path.arcs().stream().anyMatch(arc -> arc.difficulty() >= 4)) {
            risks.add("陡坡路段，下坡伤膝");
        }
        if (path.arcs().stream().anyMatch(arc -> "STEP".equals(arc.surface()) && arc.difficulty() >= 4)) {
            risks.add("连续台阶，注意节奏");
        }
        if (path.distanceM() >= 6000) {
            risks.add("里程较长，建议自备 2L 水");
        }
        if (path.arcs().stream().anyMatch(arc -> "DIRT".equals(arc.surface()))) {
            risks.add("含土路，雨天湿滑");
        }
        return risks;
    }

    private String resolveName(String optionKey, Poi target) {
        return switch (optionKey) {
            case "SUMMIT" -> "登顶·大梧桐";
            case "HALF" -> "P4".equals(target.getNodeCode()) ? "半程·小梧桐折返" : "半程·好汉坡折返";
            case "LEISURE" -> "轻松看景·恩上";
            default -> "自定义路线";
        };
    }

    private int nextVersion(Long tripId) {
        List<Plan> plans = planMapper.selectList(new LambdaQueryWrapper<Plan>()
                .eq(Plan::getTripId, tripId)
                .orderByDesc(Plan::getVersion));
        return plans.isEmpty() ? 1 : plans.get(0).getVersion() + 1;
    }

    private void insertLegs(Plan plan, GraphService.Path path, LocalDateTime startAt) {
        int seq = 1;
        int cumulative = 0;
        for (GraphService.Arc arc : path.arcs()) {
            PlanLeg leg = new PlanLeg();
            leg.setPlanId(plan.getId());
            leg.setSeq(seq++);
            leg.setFromPoiId(arc.fromId());
            leg.setToPoiId(arc.toId());
            leg.setEdgeId(arc.edgeId());
            leg.setDistanceM(arc.distanceM());
            leg.setAscentM(arc.ascentM());
            leg.setDurationMin(arc.durationMin());
            cumulative += arc.durationMin();
            leg.setArriveAt(startAt.plusMinutes(cumulative));
            planLegMapper.insert(leg);
        }
    }

    private void insertProgress(Trip trip, Plan plan, Poi entry) {
        Progress progress = new Progress();
        progress.setTripId(trip.getId());
        progress.setPlanId(plan.getId());
        progress.setCurrentPoiId(entry.getId());
        progress.setCheckedCodes(entry.getNodeCode());
        progress.setWalkedM(0);
        progress.setElapsedS(0);
        progress.setSteps(0);
        progress.setBaseSteps(0);
        progress.setStepsSource("ESTIMATE");
        progress.setUpdatedAt(LocalDateTime.now());
        progressMapper.insert(progress);
    }

    private PlanLegItem toLegItem(PlanLeg leg, Map<Long, Poi> pois) {
        PlanLegItem item = new PlanLegItem();
        item.setSeq(leg.getSeq());
        item.setFromPoiId(leg.getFromPoiId());
        item.setToPoiId(leg.getToPoiId());
        Poi from = pois.get(leg.getFromPoiId());
        Poi to = pois.get(leg.getToPoiId());
        if (from != null) {
            item.setFromPoi(from.getName());
            item.setFromCode(from.getNodeCode());
        }
        if (to != null) {
            item.setToPoi(to.getName());
            item.setToCode(to.getNodeCode());
        }
        item.setDistanceM(leg.getDistanceM());
        item.setAscentM(leg.getAscentM());
        item.setDurationMin(leg.getDurationMin());
        item.setArriveAt(leg.getArriveAt());
        return item;
    }


    /** 按 seq 升序取某计划的全部段。 */
    private List<PlanLeg> legs(Long planId) {
        return planLegMapper.selectList(new LambdaQueryWrapper<PlanLeg>()
                .eq(PlanLeg::getPlanId, planId)
                .orderByAsc(PlanLeg::getSeq));
    }

    /** 校验计划归属并返回；不存在 404，非本行程 400。 */
    private Plan requirePlanOfTrip(Long planId, Trip trip) {
        Plan plan = planMapper.selectById(planId);
        if (plan == null || !plan.getTripId().equals(trip.getId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "计划不存在");
        }
        return plan;
    }

    private Progress progressOf(Plan plan) {
        Progress progress = progressMapper.selectOne(new LambdaQueryWrapper<Progress>()
                .eq(Progress::getPlanId, plan.getId())
                .last("LIMIT 1"));
        if (progress == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "该计划还没有进度记录");
        }
        return progress;
    }

    /** 变更原因白名单；分队必须走 split 接口。 */
    private String normalizeReason(String reason) {
        Set<String> allowed = Set.of("USER", "BODY", "WEATHER", "CLOSURE", "TIME", "RESTORE");
        String value = StringUtils.hasText(reason) ? reason.trim() : "USER";
        if (!allowed.contains(value)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "变更原因不正确；分队请用 split 接口");
        }
        return value;
    }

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

    /** 把旧计划的若干段原样搬到新计划（已走段必须保留，总里程才不清零）。 */
    private void copyLegs(Long fromPlanId, Long toPlanId, List<PlanLeg> source) {
        for (PlanLeg leg : source) {
            PlanLeg copy = cloneLeg(leg, leg.getSeq(), leg.getArriveAt());
            copy.setPlanId(toPlanId);
            planLegMapper.insert(copy);
        }
    }

    /** 复制一条分段（不落库），供已走段搬到新计划与预览共用。 */
    private PlanLeg cloneLeg(PlanLeg leg, int seq, LocalDateTime arriveAt) {
        PlanLeg copy = new PlanLeg();
        copy.setSeq(seq);
        copy.setFromPoiId(leg.getFromPoiId());
        copy.setToPoiId(leg.getToPoiId());
        copy.setEdgeId(leg.getEdgeId());
        copy.setDistanceM(leg.getDistanceM());
        copy.setAscentM(leg.getAscentM());
        copy.setDurationMin(leg.getDurationMin());
        copy.setArriveAt(arriveAt);
        return copy;
    }

    /** 新版本沿用当前位置与已走数据，否则成绩单会把走过的路算没。 */
    private void copyProgress(Plan from, Plan to, Progress source) {
        Progress progress = new Progress();
        progress.setTripId(to.getTripId());
        progress.setPlanId(to.getId());
        progress.setCurrentPoiId(source.getCurrentPoiId());
        progress.setCheckedCodes(source.getCheckedCodes());
        progress.setWalkedM(source.getWalkedM());
        progress.setElapsedS(source.getElapsedS());
        progress.setSteps(source.getSteps());
        progress.setBaseSteps(source.getBaseSteps());
        progress.setStepsSource(source.getStepsSource());
        progress.setUpdatedAt(LocalDateTime.now());
        progressMapper.insert(progress);
    }

    /** 两个版本的差异：里程/耗时/爬升增减 + 放弃 + 保留 + 出口变化。 */
    private PlanDiff compare(Long fromId, Long toId) {
        Plan from = planMapper.selectById(fromId);
        Plan to = planMapper.selectById(toId);
        if (from == null || to == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "计划不存在");
        }
        return compare(from, legs(fromId), to, legs(toId));
    }

    /** 差异计算主体：新旧分段都由调用方给出，预览态传的是未落库的 legs。 */
    private PlanDiff compare(Plan from, List<PlanLeg> fromLegs, Plan to, List<PlanLeg> toLegs) {
        List<Long> fromChain = chain(fromLegs);
        List<Long> toChain = chain(toLegs);

        PlanDiff diff = new PlanDiff();
        diff.setFromPlanId(from.getId());
        diff.setToPlanId(to.getId());
        diff.setDistanceDeltaM(nullToZero(to.getTotalDistanceM()) - nullToZero(from.getTotalDistanceM()));
        diff.setDurationDeltaMin(nullToZero(to.getTotalDurationMin()) - nullToZero(from.getTotalDurationMin()));
        diff.setAscentDeltaM(nullToZero(to.getTotalAscentM()) - nullToZero(from.getTotalAscentM()));
        diff.setDroppedNodes(fromChain.stream()
                .filter(id -> !toChain.contains(id))
                .map(this::brief)
                .toList());
        diff.setKeptNodes(fromChain.stream()
                .filter(toChain::contains)
                .map(this::brief)
                .toList());
        diff.setExitChanged(!Objects.equals(from.getExitPoiId(), to.getExitPoiId()));
        return diff;
    }

    private NodeBrief brief(Long poiId) {
        NodeBrief brief = new NodeBrief();
        brief.setPoiId(poiId);
        Poi poi = poiMapper.selectById(poiId);
        if (poi != null) {
            brief.setNodeCode(poi.getNodeCode());
            brief.setName(poi.getName());
        }
        return brief;
    }

    private int nullToZero(Integer value) {
        return value == null ? 0 : value;
    }

    private Poi requirePoi(Long id) {
        Poi poi = poiMapper.selectById(id);
        if (poi == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "节点不存在");
        }
        return poi;
    }

    private Poi requirePoiByCode(String code) {
        return findPoiByCode(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "目标节点暂未收录：" + code));
    }

    private Optional<Poi> findPoiByCode(String code) {
        return Optional.ofNullable(poiMapper.selectOne(new LambdaQueryWrapper<Poi>()
                .eq(Poi::getNodeCode, code)
                .last("LIMIT 1")));
    }

    /**
     * 一次变更推导的中间结果：old 原计划、plan 候选计划（未落库）、legs 候选分段（未落库）。
     */
    private record ChangeDraft(Plan old, Plan plan, List<PlanLeg> legs, Progress progress, String reason) {
    }
}
