package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.guide.dto.TripDetail;
import com.scenic.guide.modules.guide.dto.TripPlanVersion;
import com.scenic.guide.modules.guide.entity.Plan;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.Trip;
import com.scenic.guide.modules.guide.mapper.PlanMapper;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.TripMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 行程生命周期（T-V2-05）：创建行程、按行程查版本链。
 *
 * <p>入口一经锚定全程不变：创建时校验入口节点为「入口类 + 有 entry_group + 启用」，
 * 后续任何接口都不接受 entryId 变更（改入口属于重锚定，需新开行程）。</p>
 */
@Service
public class TripService {

    private static final String STATE_ACTIVE = "ACTIVE";

    private final TripMapper tripMapper;

    private final PlanMapper planMapper;

    private final PoiMapper poiMapper;

    public TripService(TripMapper tripMapper, PlanMapper planMapper, PoiMapper poiMapper) {
        this.tripMapper = tripMapper;
        this.planMapper = planMapper;
        this.poiMapper = poiMapper;
    }

    /** 创建行程。 */
    @Transactional
    public TripDetail create(Long visitorId, Long entryId) {
        Poi entry = poiMapper.selectById(entryId);
        if (entry == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "入口不存在");
        }
        if (!"入口".equals(entry.getType()) || entry.getEntryGroup() == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "该节点不是可锚定的入口，请先选择入口");
        }
        if ("DISABLED".equals(entry.getStatus())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "该入口已停用");
        }
        LocalDateTime now = LocalDateTime.now();
        Trip trip = new Trip();
        trip.setVisitorId(visitorId);
        trip.setEntryPoiId(entryId);
        trip.setStartAt(now);
        trip.setState(STATE_ACTIVE);
        trip.setChangeCount(0);
        trip.setDecisionCount(0);
        trip.setCreatedAt(now);
        trip.setUpdatedAt(now);
        tripMapper.insert(trip);
        return detail(trip);
    }

    /** 行程详情：摘要 + 版本链（按 version 升序）。 */
    public TripDetail detail(Long tripId, Long visitorId) {
        Trip trip = requireOwned(tripId, visitorId);
        return detail(trip);
    }

    /** 校验归属并返回行程；不存在 404、非本人 403。 */
    public Trip requireOwned(Long tripId, Long visitorId) {
        Trip trip = tripMapper.selectById(tripId);
        if (trip == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "行程不存在");
        }
        if (!trip.getVisitorId().equals(visitorId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权访问该行程");
        }
        return trip;
    }

    /** 当前进行中的计划 ID（无则 null），供方案/进度接口互斥判断。 */
    public Plan activePlan(Long tripId) {
        return planMapper.selectOne(new LambdaQueryWrapper<Plan>()
                .eq(Plan::getTripId, tripId)
                .eq(Plan::getStatus, "ACTIVE")
                .orderByDesc(Plan::getVersion)
                .last("LIMIT 1"));
    }

    public void touch(Trip trip) {
        trip.setUpdatedAt(LocalDateTime.now());
        tripMapper.updateById(trip);
    }

    // ---------- 内部逻辑 ----------

    private TripDetail detail(Trip trip) {
        TripDetail detail = new TripDetail();
        fill(detail, trip);
        return detail;
    }

    private void fill(TripDetail item, Trip trip) {
        Poi entry = poiMapper.selectById(trip.getEntryPoiId());
        List<Plan> plans = planMapper.selectList(new LambdaQueryWrapper<Plan>()
                .eq(Plan::getTripId, trip.getId())
                .orderByAsc(Plan::getVersion));
        item.setTripId(trip.getId());
        item.setVisitorId(trip.getVisitorId());
        item.setEntryPoiId(trip.getEntryPoiId());
        if (entry != null) {
            item.setEntryNodeCode(entry.getNodeCode());
            item.setEntryName(entry.getName());
        }
        item.setStartAt(trip.getStartAt());
        item.setEndAt(trip.getEndAt());
        item.setState(trip.getState());
        item.setChangeCount(trip.getChangeCount());
        item.setDecisionCount(trip.getDecisionCount());
        item.setPlanCount(plans.size());
        item.setPlans(plans.stream().map(this::toVersion).toList());
    }

    private TripPlanVersion toVersion(Plan plan) {
        TripPlanVersion version = new TripPlanVersion();
        version.setPlanId(plan.getId());
        version.setVersion(plan.getVersion());
        version.setBasedOnId(plan.getBasedOnId());
        version.setName(plan.getName());
        version.setStatus(plan.getStatus());
        version.setReason(plan.getReason());
        version.setGroupTag(plan.getGroupTag());
        version.setTotalDistanceM(plan.getTotalDistanceM());
        version.setTotalAscentM(plan.getTotalAscentM());
        version.setTotalDurationMin(plan.getTotalDurationMin());
        version.setCreatedAt(plan.getCreatedAt());
        return version;
    }
}
