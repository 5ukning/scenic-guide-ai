package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.modules.guide.dto.NoticeItem;
import com.scenic.guide.modules.guide.dto.RealtimeItem;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.RealtimeStatus;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.RealtimeStatusMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 实时状态与顶部提示条（F11 / T-V2-18）。
 *
 * <p>优先级（自上而下覆盖）：封闭 &gt; 超时未下撤 &gt; 风险与天气。
 * 封闭与风险来自 {@code realtime_status}，超时由 {@code plan.latest_retreat_at} 现算。</p>
 */
@Service
public class RealtimeService {

    /** 超时未下撤的提醒间隔。 */
    static final int OVERDUE_REMIND_MIN = 30;

    private final RealtimeStatusMapper realtimeStatusMapper;

    public RealtimeService(RealtimeStatusMapper realtimeStatusMapper) {
        this.realtimeStatusMapper = realtimeStatusMapper;
    }

    /** 生效中的实时状态：effective_from ≤ 现在 且（effective_to 为空 或 ≥ 现在）。 */
    public List<RealtimeItem> activeList(String targetType, String targetCode) {
        LocalDateTime now = LocalDateTime.now();
        List<RealtimeStatus> rows = realtimeStatusMapper.selectList(new LambdaQueryWrapper<RealtimeStatus>()
                .le(RealtimeStatus::getEffectiveFrom, now)
                .orderByDesc(RealtimeStatus::getEffectiveFrom));
        List<RealtimeItem> items = new ArrayList<>();
        for (RealtimeStatus row : rows) {
            if (row.getEffectiveTo() != null && row.getEffectiveTo().isBefore(now)) {
                continue;
            }
            if (StringUtils.hasText(targetType) && !targetType.equals(row.getTargetType())) {
                continue;
            }
            if (StringUtils.hasText(targetCode) && !targetCode.equals(row.getTargetCode())) {
                continue;
            }
            items.add(toItem(row));
        }
        return items;
    }

    /**
     * 行进页提示条：封闭优先、超时其次、风险最后；同级按生效时间倒序。
     *
     * <p>不做「历史封闭也提醒」——过期的记录对今天上山的人没有意义。</p>
     */
    public List<NoticeItem> notices(Trip trip, Plan plan) {
        List<NoticeItem> notices = new ArrayList<>();
        for (RealtimeItem item : activeList(null, null)) {
            if ("CLOSED".equals(item.getStatus())) {
                notices.add(closureNotice(item));
            } else if ("RISK".equals(item.getStatus())) {
                notices.add(riskNotice(item));
            }
        }
        NoticeItem overdue = overdueNotice(trip, plan);
        if (overdue != null) {
            notices.add(overdue);
        }
        notices.sort(Comparator.comparingInt((NoticeItem notice) -> rank(notice.getKind())));
        return notices;
    }

    /** 排序权重：数字越小越靠前。 */
    private int rank(String kind) {
        return switch (kind) {
            case "CLOSURE" -> 0;
            case "OVERDUE" -> 1;
            case "RISK" -> 2;
            default -> 3;
        };
    }

    private NoticeItem closureNotice(RealtimeItem item) {
        NoticeItem notice = new NoticeItem();
        notice.setKind("CLOSURE");
        notice.setLevel("DANGER");
        notice.setTitle(item.getTitle());
        notice.setDetail(StringUtils.hasText(item.getDetail())
                ? item.getDetail()
                : "该路段封闭期间方案已置灰，请改线或听现场指引");
        notice.setTargetCode(item.getTargetCode());
        notice.setActions(List.of(
                new NoticeItem.NoticeAction("CHANGE", "改路线"),
                new NoticeItem.NoticeAction("HELP", "求助")));
        return notice;
    }

    /** 风险/恶劣天气：给「改期」和「改线」两个动作，别只给一个。 */
    private NoticeItem riskNotice(RealtimeItem item) {
        NoticeItem notice = new NoticeItem();
        notice.setKind("RISK");
        notice.setLevel("WARN");
        notice.setTitle(item.getTitle());
        notice.setDetail(item.getDetail());
        notice.setTargetCode(item.getTargetCode());
        notice.setActions(List.of(
                new NoticeItem.NoticeAction("RESCHEDULE", "改期再来"),
                new NoticeItem.NoticeAction("CHANGE", "换个走法")));
        return notice;
    }

    /** 已过最晚下撤时刻且行程还没结束：每 30 分钟提醒一次。 */
    private NoticeItem overdueNotice(Trip trip, Plan plan) {
        if (trip == null || !"ACTIVE".equals(trip.getState())) {
            return null;
        }
        LocalDateTime latest = plan == null ? null : plan.getLatestRetreatAt();
        if (latest == null) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now();
        if (!now.isAfter(latest)) {
            return null;
        }
        long overdueMin = Duration.between(latest, now).toMinutes();
        long slots = overdueMin / OVERDUE_REMIND_MIN + 1;
        NoticeItem notice = new NoticeItem();
        notice.setKind("OVERDUE");
        notice.setLevel("DANGER");
        notice.setTitle("已过最晚下撤时间 " + overdueMin + " 分钟");
        notice.setDetail("闭园 19:00，天黑前务必下山。就近下撤并告知同行人，不要继续往上走。");
        notice.setRemindAt(latest.plusMinutes(slots * OVERDUE_REMIND_MIN));
        notice.setActions(List.of(
                new NoticeItem.NoticeAction("HELP", "联系景区"),
                new NoticeItem.NoticeAction("CHANGE", "改走下撤线")));
        return notice;
    }

    private RealtimeItem toItem(RealtimeStatus row) {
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
}
