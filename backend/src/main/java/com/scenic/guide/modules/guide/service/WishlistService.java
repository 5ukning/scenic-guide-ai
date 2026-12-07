package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.guide.dto.WishlistItem;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.VisitWishlist;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.VisitWishlistMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 下次清单（T-V2-11 结算页的「加入下次清单」；列表与删除由 T-V2-22 补）。
 *
 * <p>幂等：同一游客同一节点只留一条，重复加入返回已有记录而不是报错。</p>
 */
@Service
public class WishlistService {

    private final VisitWishlistMapper wishlistMapper;

    private final PoiMapper poiMapper;

    public WishlistService(VisitWishlistMapper wishlistMapper, PoiMapper poiMapper) {
        this.wishlistMapper = wishlistMapper;
        this.poiMapper = poiMapper;
    }

    /** 加入清单；已存在则原样返回。 */
    @Transactional
    public WishlistItem add(Long visitorId, Long tripId, Long poiId) {
        Poi poi = poiMapper.selectById(poiId);
        if (poi == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "节点不存在");
        }
        VisitWishlist existing = wishlistMapper.selectOne(new LambdaQueryWrapper<VisitWishlist>()
                .eq(VisitWishlist::getVisitorId, visitorId)
                .eq(VisitWishlist::getPoiId, poiId)
                .last("LIMIT 1"));
        if (existing == null) {
            existing = new VisitWishlist();
            existing.setVisitorId(visitorId);
            existing.setPoiId(poiId);
            existing.setSourceTripId(tripId);
            existing.setCreatedAt(LocalDateTime.now());
            wishlistMapper.insert(existing);
        }
        return toItem(existing, poi);
    }

    /** 当前游客的清单（按加入时间倒序）。 */
    public List<WishlistItem> list(Long visitorId) {
        List<VisitWishlist> rows = wishlistMapper.selectList(new LambdaQueryWrapper<VisitWishlist>()
                .eq(VisitWishlist::getVisitorId, visitorId)
                .orderByDesc(VisitWishlist::getCreatedAt));
        return rows.stream()
                .map(row -> toItem(row, poiMapper.selectById(row.getPoiId())))
                .toList();
    }

    /**
     * 从清单里删掉一个节点；幂等，删不存在的也当成功。
     *
     * <p>清单是"以后想去"的备忘，用户点删除就该直接消失，不该弹"找不到"。</p>
     */
    @Transactional
    public void remove(Long visitorId, Long poiId) {
        wishlistMapper.delete(new LambdaQueryWrapper<VisitWishlist>()
                .eq(VisitWishlist::getVisitorId, visitorId)
                .eq(VisitWishlist::getPoiId, poiId));
    }

    private WishlistItem toItem(VisitWishlist row, Poi poi) {
        WishlistItem item = new WishlistItem();
        item.setId(row.getId());
        item.setPoiId(row.getPoiId());
        if (poi != null) {
            item.setNodeCode(poi.getNodeCode());
            item.setName(poi.getName());
            item.setOneLine(poi.getNoteLine());
        }
        item.setSourceTripId(row.getSourceTripId());
        item.setCreatedAt(row.getCreatedAt());
        return item;
    }
}
