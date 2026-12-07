package com.scenic.guide.modules.guide.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.modules.guide.dto.DataBar;
import com.scenic.guide.modules.guide.dto.GuidanceData;
import com.scenic.guide.modules.guide.dto.NoticeItem;
import com.scenic.guide.modules.guide.dto.RouteNodeItem;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Trip;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 给对话补一段「当前行程」上下文（F10）。
 *
 * <p>行进页问一句「还有多远」「现在折返来得及吗」这类问题，不带上下文就只能得到泛泛的答案。
 * 这里把 {@link ProgressService#guidance} 已经算好的数据压成一段文字塞进 prompt，
 * 不另算一套口径——里程、剩余时间、最晚下撤都必须与页面上的数字一致，否则用户会挑出矛盾。</p>
 *
 * <p><strong>取不到就返回 null，绝不抛错。</strong>对话是副功能，行程上下文只是锦上添花；
 * 因为「这条行程不是你的」而把整段问答拒掉，是拿次要功能挡住了主功能。</p>
 */
@Service
public class GuideChatContextService {

    private final CurrentVisitor currentVisitor;

    private final TripService tripService;

    private final ProgressService progressService;

    private final GraphService graphService;

    public GuideChatContextService(CurrentVisitor currentVisitor, TripService tripService,
            ProgressService progressService, GraphService graphService) {
        this.currentVisitor = currentVisitor;
        this.tripService = tripService;
        this.progressService = progressService;
        this.graphService = graphService;
    }

    /**
     * 行程上下文文本；没传行程、行程不属于本人、或计算失败时返回 null。
     *
     * @param tripId 行程 ID，可空
     * @param planId 计划 ID，可空（分队后用来指明问的是哪一队）
     */
    public Context context(Long tripId, Long planId) {
        if (tripId == null) {
            return null;
        }
        GuidanceData guidance;
        Trip trip;
        try {
            Long visitorId = currentVisitor.requireVisitorId();
            trip = tripService.requireOwned(tripId, visitorId);
            guidance = progressService.guidance(trip, planId);
        } catch (BusinessException ex) {
            return null;
        }
        if (guidance == null) {
            return null;
        }
        return new Context(render(trip, guidance), brief(trip, guidance));
    }

    /**
     * 上下文的两副面孔：
     *
     * <ul>
     *   <li>{@code prompt} 塞进模型提示词，说清节点与各项数字；</li>
     *   <li>{@code brief} 留给「模型不可用」时的兜底——直接把页面上的数字还给游客，
     *       比回一句"知识库中没有相关内容"有用得多，而且数字本来就是算出来的，不算编造。</li>
     * </ul>
     */
    public record Context(String prompt, String brief) {
    }

    /** 压成 5–7 行：只说数字与结论，不塞节点清单，省下 token 留给知识片段。 */
    private String render(Trip trip, GuidanceData guidance) {
        Map<Long, Poi> pois = graphService.pois();
        DataBar bar = guidance.getDataBar();
        List<RouteNodeItem> nodes = guidance.getNodes() == null ? List.of() : guidance.getNodes();

        StringBuilder sb = new StringBuilder("【当前行程】\n");
        Poi entry = pois.get(trip.getEntryPoiId());
        if (entry != null) {
            sb.append("入口：").append(entry.getName()).append('\n');
        }
        String current = nameOf(pois, nodes, "CURRENT");
        String target = nameOf(pois, nodes, "FUTURE");
        if (current != null) {
            sb.append("当前所在：").append(current).append('\n');
        }
        if (target != null) {
            sb.append("计划目标：").append(target).append('\n');
        }
        if (bar != null) {
            sb.append("剩余里程约 ").append(km(bar.getRemainingM()))
                    .append("，剩余耗时约 ").append(minutes(bar.getRemainingMin())).append('\n');
            sb.append("已走 ").append(km(bar.getWalkedM()))
                    .append("，已用 ").append(minutes(bar.getElapsedS() == null ? null : bar.getElapsedS() / 60))
                    .append('\n');
        }
        sb.append("是否还来得及下撤：")
                .append(Boolean.TRUE.equals(guidance.getRetreatAvailable()) ? "来得及" : "已经偏晚，建议就近下撤")
                .append('\n');
        if (trip.getChangeCount() != null && trip.getChangeCount() > 0) {
            sb.append("今天已改线 ").append(trip.getChangeCount()).append(" 次\n");
        }
        List<String> notices = new ArrayList<>();
        if (guidance.getNotices() != null) {
            for (NoticeItem item : guidance.getNotices()) {
                notices.add(item.getTitle());
            }
        }
        if (!notices.isEmpty()) {
            sb.append("现场提示：").append(String.join("；", notices)).append('\n');
        }
        sb.append("（以上为背景信息，用于回答问题；你不能替游客执行任何操作。）");
        return sb.toString();
    }

    /** 一句话摘要：剩多远、多久、现在在哪；模型挂了直接回这句。 */
    private String brief(Trip trip, GuidanceData guidance) {
        DataBar bar = guidance.getDataBar();
        List<RouteNodeItem> nodes = guidance.getNodes() == null ? List.of() : guidance.getNodes();
        String current = nameOf(graphService.pois(), nodes, "CURRENT");
        StringBuilder sb = new StringBuilder();
        if (current != null) {
            sb.append("你现在在「").append(current).append("」");
        }
        if (bar != null) {
            if (sb.length() > 0) {
                sb.append("，");
            }
            sb.append("剩余约 ").append(km(bar.getRemainingM()))
                    .append("、约 ").append(minutes(bar.getRemainingMin()));
        }
        if (!Boolean.TRUE.equals(guidance.getRetreatAvailable())) {
            sb.append("；已过最晚下撤时刻，建议就近下撤");
        }
        return sb.toString();
    }

    private String nameOf(Map<Long, Poi> pois, List<RouteNodeItem> nodes, String status) {
        for (RouteNodeItem node : nodes) {
            if (status.equals(node.getStatus())) {
                return node.getName();
            }
        }
        return null;
    }

    private String km(Integer meters) {
        if (meters == null) {
            return "未知";
        }
        return String.format("%.1f km", meters / 1000.0);
    }

    private String minutes(Integer min) {
        if (min == null) {
            return "未知";
        }
        return min + " 分钟";
    }
}
