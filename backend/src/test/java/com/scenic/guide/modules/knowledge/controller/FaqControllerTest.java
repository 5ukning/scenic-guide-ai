package com.scenic.guide.modules.knowledge.controller;

import com.scenic.guide.common.PageResult;
import com.scenic.guide.modules.knowledge.dto.FaqItem;
import com.scenic.guide.modules.knowledge.service.FaqService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class FaqControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FaqService faqService;

    private FaqItem item() {
        FaqItem item = new FaqItem();
        item.setId(1L);
        item.setQuestion("景区几点开门？");
        item.setAnswer("早上 8 点。");
        item.setEnabled(true);
        return item;
    }

    @Test
    void listReturnsPageResult() throws Exception {
        when(faqService.list(1, 10)).thenReturn(PageResult.of(List.of(item()), 1, 1, 10));

        mockMvc.perform(get("/api/knowledge/faqs").param("current", "1").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].question").value("景区几点开门？"));
    }

    @Test
    void createReturnsFaqItem() throws Exception {
        when(faqService.create(any())).thenReturn(item());

        mockMvc.perform(post("/api/knowledge/faqs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"景区几点开门？\",\"answer\":\"早上 8 点。\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.enabled").value(true));
    }

    @Test
    void deleteReturnsOk() throws Exception {
        mockMvc.perform(delete("/api/knowledge/faqs/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void getReturnsFaqItem() throws Exception {
        when(faqService.get(eq(1L))).thenReturn(item());

        mockMvc.perform(get("/api/knowledge/faqs/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.question").value("景区几点开门？"));
    }
}
