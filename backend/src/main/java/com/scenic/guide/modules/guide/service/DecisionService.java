package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.guide.dto.DecisionCard;
import com.scenic.guide.modules.guide.dto.DecisionOption;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Progress;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.PlanMapper;
import com.scenic.guide.modules.guide.mapper.ProgressMapper;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 决策点干预（T-V2-13，F4）：只在枢纽白名单主动弹卡，单次游览最多 3 张。
 *
 * <p>设计取舍：</p>
 * <ul>
 *   <li><b>只在枢纽弹</b>：H1 凤凰台 / H2 蝴蝶谷 / H3 好汉坡广场 / H5 汇合口 / P4 小梧桐。
 *       这些点往上走之后就没有像样的撤退机会了，才值得打断用户。</li>
 *   <li><b>计数只在打卡时增长</b>：{@code offerOnCheckin} 返回即计入 trip.decision_count；
 *       单纯查询（{@code peek}，用于刷新页面）不长计数，否则刷新三次就把额度用光。</li>
 *   <li><b>报警门槛</b>：(19:00 − 现在) &lt; 到出口耗时 + 30min 才算「时间不够」，
 *       平时只做常规提示，不制造焦虑。</li>
 * </ul>
 */
@Service
public class DecisionService {

    /** 枢纽白名单。 */
    private static final Set<String> HUB_CODES = Set.of("H1", "H2", "H3", "H5", "P4");

    /** 单次游览最多弹卡次数。 */
    public static final int MAX_CARDS = 3;

    /** 剩下不足这么多分钟就高亮报警。 */
    private static final int WARN_MINUTES = 30;

    private final PlanMapper planMapper;

    private final ProgressMapper progressMapper;

    private final TripService tripService;

    private final GraphService graphService;

    public DecisionService(PlanMapper planMapper, ProgressMapper progressMapper, TripService tripService,
            GraphService graphService) {
        this.planMapper = planMapper;
        this.progressMapper = progressMapper;
        this.tripService = tripService;
        this.graphService = graphService;
    }

    /**
     * 查询用：不消耗决策次数。
     *
     * <p>必须显式传 {@code poiId} 才出卡——否则每次刷新行进页都会在同一个枢纽重复弹窗，
     * 用户会被反复打断。「到达即弹」只发生在打卡那一刻。</p>
     */
    public DecisionCard peek(Trip trip, Long planId, Long poiId) {
        if (poiId == null) {
            return null;
        }
        Plan plan = requirePlan(trip, planId);
        Progress progress = requireProgress(plan);
        if (!shouldOffer(trip, poiId)) {
            return null;
        }
        return build(trip, plan, progress, poiId);
    }

    /** 打卡落地：返回即计一次，超过 3 次不再返回。 */
    public DecisionCard offerOnCheckin(Trip trip, Plan plan, Progress progress, Poi poi) {
        if (!shouldOffer(trip, poi.getId())) {
            return null;
        }
        DecisionCard card = build(trip, plan, progress, poi.getId());
        if (card == null) {
            return null;
        }
        int used = trip.getDecisionCount() == null ? 0 : trip.getDecisionCount();
        trip.setDecisionCount(used + 1);
        tripService.touch(trip);
        return card;
    }

    // ---------- 内部逻辑 ----------

    private boolean shouldOffer(Trip trip, Long poiId) {
        int used = trip.getDecisionCount() == null ? 0 : trip.getDecisionCount();
        if (used >= MAX_CARDS) {
            return false;
        }
        Poi poi = graphService.pois().get(poiId);
        return poi != null && HUB_CODES.contains(poi.getNodeCode());
    }

    private DecisionCard build(Trip trip, Plan plan, Progress progress, Long currentId) {
        Map<Long, Poi> pois = graphService.pois();
        Poi current = pois.get(currentId);
        if (current == null) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now();

        // 折返段：回到计划出口，没有指定出口就原路回入口
        Long backTo = plan.getExitPoiId() != null ? plan.getExitPoiId() : trip.getEntryPoiId();
        Optional<GraphService.Path> backPath = graphService.shortestPath(currentId, backTo);
        LocalDateTime retreatAt = backPath
                .map(path -> graphService.latestRetreatAt(path, now))
                .orElse(now.toLocalDate().atTime(GraphService.CLOSING_TIME)
                        .minusMinutes(GraphService.SAFETY_MARGIN_MIN));
        int warnLeft = (int) Duration.between(now, retreatAt).toMinutes();

        DecisionCard card = new DecisionCard();
        card.setPoiId(currentId);
        card.setNodeCode(current.getNodeCode());
        card.setTitle(titleOf(current));
        card.setReason(reasonOf(trip, plan, progress, warnLeft));
        card.setLatestRetreatAt(retreatAt);
        card.setRemainingBeforeWarnMin(Math.max(0, warnLeft));
        card.setOptions(options(trip, plan, progress, currentId, backTo));
        return card;
    }

    private List<DecisionOption> options(Trip trip, Plan plan, Progress progress, Long currentId, Long backTo) {
        Map<Long, Poi> pois = graphService.pois();
        List<DecisionOption> options = new ArrayList<>();

        // 继续：到原定目标
        GraphService.Path remain = graphService.shortestPath(currentId, plan.getTargetPoiId()).orElse(null);
        if (remain != null && !remain.isEmpty()) {
            Poi target = pois.get(plan.getTargetPoiId());
            DecisionOption keep = new DecisionOption();
            keep.setAction("CONTINUE");
            keep.setLabel("继续走，去" + (target == null ? "目标" : target.getName()));
            keep.setDistanceM(remain.distanceM());
            keep.setDurationMin(remain.durationMin());
            keep.setGiveUp(null);
            options.add(keep);
        }

        // 折返：按到出口/入口的下行耗时计
        GraphService.Path back = graphService.shortestPath(currentId, backTo).orElse(null);
        if (back != null && !back.isEmpty()) {
            Poi exit = pois.get(backTo);
            DecisionOption turn = new DecisionOption();
            turn.setAction("BACK");
            turn.setLabel("折返到" + (exit == null ? "入口" : exit.getName()));
            turn.setDistanceM(back.distanceM());
            turn.setDurationMin(graphService.returnDurationMin(back));
            turn.setGiveUp(remain == null || remain.isEmpty() ? null : giveUpText(pois, plan));
            options.add(turn);
        }

        // 换线：换一个确实更近的下山口；比原路返回还远就不给这个选项，别拿坏选项凑数
        Poi alternative = alternativeExit(currentId, backTo, back);
        if (alternative != null && !alternative.getId().equals(plan.getTargetPoiId())) {
            Optional<GraphService.Path> altPath = graphService.shortestPath(currentId, alternative.getId());
            altPath.ifPresent(path -> {
                DecisionOption change = new DecisionOption();
                change.setAction("CHANGE");
                change.setLabel("改从" + alternative.getName() + "下山");
                change.setDistanceM(path.distanceM());
                change.setDurationMin(path.durationMin());
                change.setTargetId(alternative.getId());
                change.setGiveUp(giveUpText(pois, plan));
                options.add(change);
            });
        }
        return options;
    }

    /**
     * 换线目标：换一个下山口，不走原路。
     *
     * <p>取「除计划出口外、当前可达且下行最短」的入口。枢纽上真正能做的第三个决定是
     * 「从另一条道下去」，而不是「少走一点再上去」——后者仍然是继续。</p>
     */
    private Poi alternativeExit(Long currentId, Long backTo, GraphService.Path back) {
        if (back == null || back.isEmpty()) {
            return null;
        }
        Map<Long, Poi> pois = graphService.pois();
        Poi best = null;
        int bestMin = Integer.MAX_VALUE;
        for (Poi poi : pois.values()) {
            if (poi.getEntryGroup() == null || poi.getId().equals(currentId) || poi.getId().equals(backTo)) {
                continue;
            }
            Optional<GraphService.Path> path = graphService.shortestPath(currentId, poi.getId());
            if (path.isEmpty() || path.get().isEmpty()) {
                continue;
            }
            int minutes = path.get().durationMin();
            // 至少要比原路返回省 5%，否则算不上「换线」
            if (minutes >= back.durationMin() * 0.95) {
                continue;
            }
            if (minutes < bestMin) {
                best = poi;
                bestMin = minutes;
            }
        }
        return best;
    }

    private String giveUpText(Map<Long, Poi> pois, Plan plan) {
        Poi target = pois.get(plan.getTargetPoiId());
        return "放弃登顶，放弃" + (target == null ? "目标节点" : target.getName()) + "这个打卡点";
    }

    /** 卡标题：H3 必须是「最后一次轻松撤退」，这是全线最后一个像样的撤退点。 */
    private String titleOf(Poi poi) {
        return switch (poi.getNodeCode()) {
            case "H3" -> "最后一次轻松撤退";
            case "H1" -> "还上不上";
            case "H2" -> "半程与全程的分岔";
            case "H5" -> "汇合还是继续";
            case "P4" -> "从这里下山最近";
            default -> "要不要继续";
        };
    }

    /**
     * 弹卡原因：时间不够优先，其次体力（已走过六成里程），否则只说明这是分岔点。
     */
    private String reasonOf(Trip trip, Plan plan, Progress progress, int warnLeft) {
        if (warnLeft < 0) {
            // 已经过点了就别再安慰：这时候要的是就近下撤 + 找工作人员，而不是继续算里程
            return "时间已过：按闭园时间算，现在原路折返也赶不上 19:00，请就近走主路下撤并联系工作人员。";
        }
        if (warnLeft < WARN_MINUTES) {
            return String.format("时间不够：最晚折返只剩 %d 分钟余量，再往上走就只能在山上摸黑。", warnLeft);
        }
        int walked = progress.getWalkedM() == null ? 0 : progress.getWalkedM();
        int total = plan.getTotalDistanceM() == null ? 0 : plan.getTotalDistanceM();
        if (total > 0 && (double) walked / total >= 0.6) {
            return String.format("体力：已经走了 %d 米（全程的 %d%%），后面这段爬升最陡。",
                    walked, Math.round(walked * 100.0 / total));
        }
        return "节点：过了这里往上就没有像样的撤退点了，先想清楚再走。";
    }

    private Plan requirePlan(Trip trip, Long planId) {
        Plan plan = planId == null ? tripService.activePlan(trip.getId()) : planMapper.selectById(planId);
        if (plan == null || !plan.getTripId().equals(trip.getId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "计划不存在，请先生成方案");
        }
        return plan;
    }

    private Progress requireProgress(Plan plan) {
        Progress progress = progressMapper.selectOne(new LambdaQueryWrapper<Progress>()
                .eq(Progress::getPlanId, plan.getId())
                .last("LIMIT 1"));
        if (progress == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "该计划还没有进度记录");
        }
        return progress;
    }

}
