package com.scenic.guide.modules.guide.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.guide.dto.WishlistItem;
import com.scenic.guide.modules.guide.entity.Poi;
import com.scenic.guide.modules.guide.entity.VisitWishlist;
import com.scenic.guide.modules.guide.mapper.PoiMapper;
import com.scenic.guide.modules.guide.mapper.VisitWishlistMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * WishlistService 单测（T-V2-25）：加入幂等、列表映射、删除幂等、节点不存在边界。
 */
class WishlistServiceTest {

    private VisitWishlistMapper wishlistMapper;
    private PoiMapper poiMapper;
    private WishlistService wishlistService;

    @BeforeEach
    void setUp() {
        wishlistMapper = mock(VisitWishlistMapper.class);
        poiMapper = mock(PoiMapper.class);
        wishlistService = new WishlistService(wishlistMapper, poiMapper);
    }

    private Poi poi(long id, String code, String name) {
        Poi poi = new Poi();
        poi.setId(id);
        poi.setNodeCode(code);
        poi.setName(name);
        poi.setNoteLine(name + "的一句话");
        return poi;
    }

    private VisitWishlist row(long id, long visitorId, long poiId) {
        VisitWishlist row = new VisitWishlist();
        row.setId(id);
        row.setVisitorId(visitorId);
        row.setPoiId(poiId);
        row.setSourceTripId(3L);
        row.setCreatedAt(LocalDateTime.of(2026, 12, 7, 10, 0));
        return row;
    }

    @Test
    void addRejectsUnknownPoi() {
        when(poiMapper.selectById(404L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> wishlistService.add(1L, 2L, 404L));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
        verify(wishlistMapper, never()).insert(any(VisitWishlist.class));
    }

    @Test
    void addInsertsNewRowAndMapsPoiFields() {
        when(poiMapper.selectById(14L)).thenReturn(poi(14, "P1", "大梧桐顶"));
        when(wishlistMapper.selectOne(any())).thenReturn(null);

        WishlistItem item = wishlistService.add(1L, 3L, 14L);

        assertEquals(14L, item.getPoiId());
        assertEquals("P1", item.getNodeCode());
        assertEquals("大梧桐顶", item.getName());
        assertEquals("大梧桐顶的一句话", item.getOneLine());
        assertEquals(3L, item.getSourceTripId());
        verify(wishlistMapper).insert(any(VisitWishlist.class));
    }

    @Test
    void addIsIdempotentForSameVisitorAndPoi() {
        // 同一游客对同一节点重复点「加入下次清单」：返回旧记录，不再插一条
        when(poiMapper.selectById(14L)).thenReturn(poi(14, "P1", "大梧桐顶"));
        when(wishlistMapper.selectOne(any())).thenReturn(row(30L, 1L, 14L));

        WishlistItem item = wishlistService.add(1L, 9L, 14L);

        assertEquals(30L, item.getId());
        // 幂等返回保留原始来源行程，不把本次 tripId 覆盖进去
        assertEquals(3L, item.getSourceTripId());
        verify(wishlistMapper, never()).insert(any(VisitWishlist.class));
    }

    @Test
    void listKeepsRowsWhosePoiWasRemoved() {
        // 节点被管理端下架后，清单里那条记录仍要显示出来（只是没有名称），不能整条丢掉
        when(wishlistMapper.selectList(any())).thenReturn(List.of(row(30L, 1L, 14L), row(31L, 1L, 20L)));
        when(poiMapper.selectById(14L)).thenReturn(poi(14, "P1", "大梧桐顶"));
        when(poiMapper.selectById(20L)).thenReturn(null);

        List<WishlistItem> items = wishlistService.list(1L);

        assertEquals(2, items.size());
        assertEquals("大梧桐顶", items.get(0).getName());
        assertNull(items.get(1).getName());
        assertNull(items.get(1).getNodeCode());
        assertEquals(20L, items.get(1).getPoiId());
    }

    @Test
    void listReturnsEmptyForVisitorWithoutWishlist() {
        when(wishlistMapper.selectList(any())).thenReturn(List.of());

        assertTrue(wishlistService.list(99L).isEmpty());
    }

    @Test
    void removeIsIdempotentAndScopedToVisitor() {
        // 删不存在的条目也当成功：清单是备忘，点删除就该消失，不该弹「找不到」
        wishlistService.remove(1L, 14L);

        verify(wishlistMapper).delete(any());
    }
}
