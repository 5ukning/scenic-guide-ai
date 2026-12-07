package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.modules.guide.dto.HelpData;
import com.scenic.guide.modules.guide.dto.HelpExit;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Progress;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.PlanMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.ProgressMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 求助信息（F12 / T-V2-19）。
 *
 * <p>三条硬约束，别为了"更贴心"破坏它们：</p>
 * <ol>
 *   <li><b>只给电话与最近下撤点</b>，不推断用户在哪个坐标、不给 AED 位置；</li>
 *   <li>下撤点按 progress 的当前节点在图上算最短路，**不是**按 GPS；</li>
 *   <li>求助入口不依赖对话：问答挂了也要能一点就出电话。</li>
 * </ol>
 */
@Service
public class HelpService {

    /** 景区救援电话（功能文档固定值，全山一致，不按节点变）。 */
    static final String HOTLINE = "0755-25708918";

    static final String POLICE = "110";

    private static final String NOTE = "无信号时以现场公告与工作人员指引为准；这里不推断你的实时位置。";

    /** 方向描述里最多点几个途经节点，点多了反而记不住。 */
    private static final int DIRECTION_VIA_LIMIT = 2;

    private final PoiMapper poiMapper;

    private final ProgressMapper progressMapper;

    private final PlanMapper planMapper;

    private final GraphService graphService;

    private final TripService tripService;

    public HelpService(PoiMapper poiMapper, ProgressMapper progressMapper, PlanMapper planMapper,
            GraphService graphService, TripService tripService) {
        this.poiMapper = poiMapper;
        this.progressMapper = progressMapper;
        this.planMapper = planMapper;
        this.graphService = graphService;
        this.tripService = tripService;
    }

    /**
     * 求助信息。trip 为 null 时只返回电话，不猜位置。
     */
    public HelpData help(Trip trip, Long planId) {
        HelpData data = new HelpData();
        data.setHotline(HOTLINE);
        data.setPolice(POLICE);
        data.setNote(NOTE);
        if (trip == null) {
            return data;
        }
        Plan plan = resolvePlan(trip, planId);
        if (plan == null) {
            return data;
        }
        Progress progress = progressMapper.selectOne(new LambdaQueryWrapper<Progress>()
                .eq(Progress::getPlanId, plan.getId())
                .last("LIMIT 1"));
        if (progress == null || progress.getCurrentPoiId() == null) {
            return data;
        }
        data.setNearestExit(nearestExit(progress.getCurrentPoiId()));
        return data;
    }

    /**
     * 定位当前计划：显式 planId 优先，否则取生效版本。
     *
     * <p>求助是救急路径，计划对不上时**降级成只给电话**，不抛错挡住用户。</p>
     */
    private Plan resolvePlan(Trip trip, Long planId) {
        if (planId != null) {
            Plan plan = planMapper.selectById(planId);
            return plan != null && trip.getId().equals(plan.getTripId()) ? plan : null;
        }
        return tripService.activePlan(trip.getId());
    }

    /** 在所有出入口里挑"下行耗时最短"的那个；同耗时取距离近的。 */
    private HelpExit nearestExit(Long currentId) {
        List<Poi> exits = poiMapper.selectList(new LambdaQueryWrapper<Poi>()
                .eq(Poi::getType, "入口")
                .ne(Poi::getId, currentId)
                .orderByAsc(Poi::getSortNo));
        Map<Long, Poi> pois = graphService.pois();

        HelpExit best = null;
        int bestMin = Integer.MAX_VALUE;
        int bestM = Integer.MAX_VALUE;
        for (Poi exit : exits) {
            Optional<GraphService.Path> path = graphService.shortestPath(currentId, exit.getId());
            if (path.isEmpty() || path.get().isEmpty()) {
                continue;
            }
            GraphService.Path p = path.get();
            int minutes = graphService.returnDurationMin(p);
            if (minutes < bestMin || (minutes == bestMin && p.distanceM() < bestM)) {
                bestMin = minutes;
                bestM = p.distanceM();
                best = new HelpExit();
                best.setPoiId(exit.getId());
                best.setNodeCode(exit.getNodeCode());
                best.setName(exit.getName());
                best.setDistanceM(p.distanceM());
                best.setDurationMin(minutes);
                best.setDirection(direction(p, exit, pois));
            }
        }
        return best;
    }

    /**
     * 方向描述：一条边就到说「沿原路折返」，多条边说清经哪几个点。
     *
     * <p>措辞刻意保守——只能说图上怎么走，不能说"你在哪个坡"。</p>
     */
    private String direction(GraphService.Path path, Poi exit, Map<Long, Poi> pois) {
        List<Long> ids = path.nodeIds();
        if (ids.size() <= 2) {
            return String.format("沿原路折返，向 %s（%s）方向", exit.getName(), exit.getNodeCode());
        }
        List<String> via = new ArrayList<>();
        for (int i = 1; i < ids.size() - 1 && via.size() < DIRECTION_VIA_LIMIT; i++) {
            Poi poi = pois.get(ids.get(i));
            if (poi != null) {
                via.add(poi.getName());
            }
        }
        if (via.isEmpty()) {
            return String.format("向 %s（%s）方向", exit.getName(), exit.getNodeCode());
        }
        return String.format("经 %s，向 %s（%s）方向", String.join("、", via), exit.getName(), exit.getNodeCode());
    }
}
