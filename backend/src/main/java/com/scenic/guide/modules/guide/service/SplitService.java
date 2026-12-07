package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.guide.dto.NoticeItem;
import com.scenic.guide.modules.guide.dto.PlanDetail;
import com.scenic.guide.modules.guide.dto.PlanSplitRequest;
import com.scenic.guide.modules.guide.dto.SplitContext;
import com.scenic.guide.modules.guide.dto.TripSplitResult;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.PlanLeg;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Progress;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.PlanLegMapper;
import com.scenic.guide.modules.guide.mapper.PlanMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.ProgressMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 分队模式（F6 / T-V2-15）。
 *
 * <p>三条规则：</p>
 * <ol>
 *   <li>分队产生<b>两条独立计划</b>（groupTag=A/B）与<b>两条独立 progress</b>，
 *       一队打卡不影响另一队的里程与步数；</li>
 *   <li><b>不计入 change_count</b>——分队不是"改主意"，统计口径上要区分开；</li>
 *   <li>提醒只基于<b>约定汇合时刻</b>推，不假装知道对方走到哪了。</li>
 * </ol>
 */
@Service
public class SplitService {

    /** 汇合前多久开始提醒。 */
    static final int MEET_REMIND_MIN = 15;

    /** 超时多久从"催一下"升级为"给等待与求助建议"。 */
    static final int MEET_OVERDUE_MIN = 30;

    private final PlanMapper planMapper;

    private final PlanLegMapper planLegMapper;

    private final ProgressMapper progressMapper;

    private final PoiMapper poiMapper;

    private final GraphService graphService;

    private final TripService tripService;

    private final PlanService planService;

    public SplitService(PlanMapper planMapper, PlanLegMapper planLegMapper, ProgressMapper progressMapper,
            PoiMapper poiMapper, GraphService graphService, TripService tripService, PlanService planService) {
        this.planMapper = planMapper;
        this.planLegMapper = planLegMapper;
        this.progressMapper = progressMapper;
        this.poiMapper = poiMapper;
        this.graphService = graphService;
        this.tripService = tripService;
        this.planService = planService;
    }

    /**
     * 分队：以当前节点为分叉点，各自走向 targetA / targetB，约定在 meetPoi 汇合。
     */
    @Transactional
    public TripSplitResult split(Trip trip, PlanSplitRequest request) {
        if (!"ACTIVE".equals(trip.getState())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "行程已结束，无法分队");
        }
        Plan old = tripService.activePlan(trip.getId());
        if (old == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "还没有生效计划，先选一个方案再分队");
        }
        if (old.getGroupTag() != null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "已经在分队中，不能再分一次");
        }
        if (Objects.equals(request.getTargetA(), request.getTargetB())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "两队目标不能是同一个节点，分开走的理由就没了");
        }
        if (request.getMeetAt() == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "要约定一个汇合时刻，否则没人知道几点碰头");
        }
        Poi meet = requirePoi(request.getMeetPoiId());
        Progress progress = progressOf(old);
        Long currentId = progress.getCurrentPoiId();

        Plan groupA = buildGroup(trip, old, progress, currentId, request.getTargetA(), "A", meet, request.getMeetAt());
        Plan groupB = buildGroup(trip, old, progress, currentId, request.getTargetB(), "B", meet, request.getMeetAt());

        // 原计划让位给两条分队计划，但记录不删
        old.setStatus("SUPERSEDED");
        planMapper.updateById(old);
        // ⑤ 分队不计入 change_count，这里刻意不动 trip.changeCount
        tripService.touch(trip);

        TripSplitResult result = new TripSplitResult();
        result.setPlans(List.of(planService.detail(groupA.getId(), trip), planService.detail(groupB.getId(), trip)));
        result.setMeetPoiId(meet.getId());
        result.setMeetAt(request.getMeetAt());
        return result;
    }

    /**
     * 行进页的分队上下文；没分队返回 null。
     */
    public SplitContext context(Plan plan, Progress progress) {
        if (plan == null || plan.getGroupTag() == null || plan.getMeetAt() == null) {
            return null;
        }
        Poi meet = plan.getMeetPoiId() == null ? null : poiMapper.selectById(plan.getMeetPoiId());
        String meetName = meet == null ? "汇合点" : meet.getName();
        boolean arrived = progress != null && plan.getMeetPoiId() != null
                && plan.getMeetPoiId().equals(progress.getCurrentPoiId());
        long minutes = Duration.between(LocalDateTime.now(), plan.getMeetAt()).toMinutes();

        SplitContext context = new SplitContext();
        context.setGroupTag(plan.getGroupTag());
        context.setMeetPoiId(plan.getMeetPoiId());
        context.setMeetName(meetName);
        context.setMeetAt(plan.getMeetAt());
        context.setMinutesToMeet((int) minutes);
        context.setArrivedAtMeet(arrived);
        context.setReminders(reminders(plan.getGroupTag(), meetName, minutes, arrived));
        context.setWaitingAdvice(waitingAdvice(meetName, minutes, arrived));
        return context;
    }

    // ---------- 内部逻辑 ----------

    private Plan buildGroup(Trip trip, Plan old, Progress progress, Long currentId, Long targetId, String tag,
            Poi meet, LocalDateTime meetAt) {
        Poi target = requirePoi(targetId);
        GraphService.Path path = graphService.shortestPath(currentId, targetId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PARAM_ERROR,
                        "两队目标都要能走通，" + target.getName() + " 当前不可达"));

        List<PlanLeg> oldLegs = legs(old.getId());
        List<Long> chain = chainOf(oldLegs);
        int currentIndex = Math.max(0, chain.indexOf(currentId));
        List<PlanLeg> walked = oldLegs.subList(0, Math.min(currentIndex, oldLegs.size()));

        LocalDateTime now = LocalDateTime.now();
        int walkedDistance = walked.stream().mapToInt(leg -> nullToZero(leg.getDistanceM())).sum();
        int walkedAscent = walked.stream().mapToInt(leg -> nullToZero(leg.getAscentM())).sum();
        int walkedDuration = walked.stream().mapToInt(leg -> nullToZero(leg.getDurationMin())).sum();

        Plan plan = new Plan();
        plan.setTripId(trip.getId());
        plan.setVersion(nextVersion(trip.getId()));
        plan.setBasedOnId(old.getId());
        plan.setBranchPoiId(currentId);
        plan.setTargetPoiId(targetId);
        plan.setExitPoiId(null);
        plan.setName(tag + " 队 · " + target.getName());
        plan.setReason("USER");
        plan.setStatus("ACTIVE");
        plan.setGroupTag(tag);
        plan.setMeetPoiId(meet.getId());
        plan.setMeetAt(meetAt);
        plan.setTotalDistanceM(walkedDistance + path.distanceM());
        plan.setTotalAscentM(walkedAscent + path.ascentM());
        plan.setTotalDurationMin(walkedDuration + path.durationMin());
        plan.setPlannedStartAt(now);
        plan.setEtaAt(now.plusMinutes(path.durationMin()));
        plan.setLatestRetreatAt(graphService.latestRetreatAt(path, now));
        plan.setCreatedAt(now);
        planMapper.insert(plan);

        int seq = 1;
        for (PlanLeg leg : walked) {
            PlanLeg copy = cloneLeg(leg, seq++, leg.getArriveAt());
            copy.setPlanId(plan.getId());
            planLegMapper.insert(copy);
        }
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
            leg.setArriveAt(now.plusMinutes(cumulative));
            planLegMapper.insert(leg);
        }
        copyProgress(trip, plan, progress);
        return plan;
    }

    /** 汇合前 15 分钟起提醒；超时 30 分钟升级为"等 + 求助"。 */
    private List<NoticeItem> reminders(String groupTag, String meetName, long minutes, boolean arrived) {
        List<NoticeItem> list = new ArrayList<>();
        if (minutes > MEET_REMIND_MIN) {
            return list;
        }
        NoticeItem notice = new NoticeItem();
        notice.setKind("SPLIT");
        notice.setTargetCode(meetName);
        if (minutes >= 0) {
            notice.setLevel("WARN");
            notice.setTitle(String.format("还有 %d 分钟就到汇合时刻", minutes));
            notice.setDetail(String.format("%s 队在 %s 汇合。%s", groupTag, meetName,
                    arrived ? "你已经到了，留意对方" : "按当前速度往前走，不用赶"));
        } else if (minutes > -MEET_OVERDUE_MIN) {
            notice.setLevel("WARN");
            notice.setTitle(String.format("已过汇合时刻 %d 分钟", -minutes));
            notice.setDetail(String.format("在 %s 再等等，别单独改道去找人。", meetName));
        } else {
            notice.setLevel("DANGER");
            notice.setTitle(String.format("已过汇合时刻 %d 分钟，仍未汇合", -minutes));
            notice.setDetail("先按下面的等待建议做，联系不上就打景区电话 0755-25708918。");
        }
        list.add(notice);
        return list;
    }

    /** 超时未汇合的等待建议：只给"等、打电话、别上山找人"这三种动作。 */
    private String waitingAdvice(String meetName, long minutes, boolean arrived) {
        if (minutes > -MEET_OVERDUE_MIN) {
            return null;
        }
        if (arrived) {
            return String.format("你已到 %s：在这里等 15 分钟并注意保暖；对方仍未到就打 0755-25708918，"
                    + "由工作人员联络，不要上山找人。", meetName);
        }
        return String.format("你还没到 %s：先往汇合点走，到了原地等 15 分钟；超过 15 分钟仍等不到就打 "
                + "0755-25708918，不要单独改道或上山找人。", meetName);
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

    private void copyProgress(Trip trip, Plan to, Progress source) {
        Progress progress = new Progress();
        progress.setTripId(trip.getId());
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

    private List<PlanLeg> legs(Long planId) {
        return planLegMapper.selectList(new LambdaQueryWrapper<PlanLeg>()
                .eq(PlanLeg::getPlanId, planId)
                .orderByAsc(PlanLeg::getSeq));
    }

    private List<Long> chainOf(List<PlanLeg> legs) {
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

    private int nextVersion(Long tripId) {
        List<Plan> plans = planMapper.selectList(new LambdaQueryWrapper<Plan>()
                .eq(Plan::getTripId, tripId)
                .orderByDesc(Plan::getVersion));
        return plans.isEmpty() ? 1 : plans.get(0).getVersion() + 1;
    }

    private Poi requirePoi(Long id) {
        Poi poi = poiMapper.selectById(id);
        if (poi == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "节点不存在");
        }
        return poi;
    }

    private int nullToZero(Integer value) {
        return value == null ? 0 : value;
    }
}
