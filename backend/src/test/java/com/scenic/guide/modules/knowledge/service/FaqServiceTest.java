package com.scenic.guide.modules.knowledge.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.common.PageResult;
import com.scenic.guide.modules.knowledge.dto.FaqItem;
import com.scenic.guide.modules.knowledge.dto.FaqSaveRequest;
import com.scenic.guide.modules.knowledge.entity.Faq;
import com.scenic.guide.modules.knowledge.mapper.FaqMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FaqServiceTest {

    private FaqMapper faqMapper;
    private FaqService faqService;

    @BeforeEach
    void setUp() {
        faqMapper = mock(FaqMapper.class);
        faqService = new FaqService(faqMapper);
    }

    private Faq faq() {
        Faq faq = new Faq();
        faq.setId(1L);
        faq.setQuestion("景区几点开门？");
        faq.setAnswer("早上 8 点。");
        faq.setEnabled(1);
        faq.setCreatedAt(LocalDateTime.of(2026, 11, 18, 9, 0));
        faq.setUpdatedAt(LocalDateTime.of(2026, 11, 18, 9, 0));
        return faq;
    }

    private FaqSaveRequest request() {
        FaqSaveRequest request = new FaqSaveRequest();
        request.setQuestion("新问题");
        request.setAnswer("新答案");
        return request;
    }

    @Test
    void listReturnsPageResult() {
        Page<Faq> page = new Page<>(1, 10);
        page.setRecords(List.of(faq()));
        page.setTotal(1);
        when(faqMapper.selectPage(any(Page.class), any())).thenReturn(page);

        PageResult<FaqItem> result = faqService.list(1, 10);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        assertEquals("景区几点开门？", result.getRecords().get(0).getQuestion());
        assertTrue(result.getRecords().get(0).getEnabled());
    }

    @Test
    void getNotFoundThrows() {
        when(faqMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> faqService.get(99L));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void createDefaultsEnabledTrue() {
        FaqItem item = faqService.create(request());

        verify(faqMapper).insert(any(Faq.class));
        assertTrue(item.getEnabled());
        assertEquals("新问题", item.getQuestion());
    }

    @Test
    void createDisabledWhenFalse() {
        FaqSaveRequest request = request();
        request.setEnabled(false);

        FaqItem item = faqService.create(request);

        assertFalse(item.getEnabled());
    }

    @Test
    void deleteNotFoundThrows() {
        when(faqMapper.deleteById(99L)).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class, () -> faqService.delete(99L));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
    }
}
