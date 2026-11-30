package com.scenic.guide.modules.admin.controller;

import com.scenic.guide.modules.admin.dto.LoginData;
import com.scenic.guide.modules.admin.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller 层测试：验证请求 / 响应字段与 api.yaml 一致、参数校验错误码。
 * addFilters=false 跳过 Spring Security 过滤器，鉴权 401/403 由连库联调验证。
 */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @Test
    void visitorLoginReturnsToken() throws Exception {
        when(authService.visitorLogin(any())).thenReturn(new LoginData("jwt-token", 7200, "VISITOR"));

        mockMvc.perform(post("/api/visitor/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"visitor01\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").value("jwt-token"))
                .andExpect(jsonPath("$.data.role").value("VISITOR"))
                .andExpect(jsonPath("$.data.expiresIn").value(7200));
    }

    @Test
    void adminLoginReturnsRole() throws Exception {
        when(authService.adminLogin(any())).thenReturn(new LoginData("admin-token", 7200, "ADMIN"));

        mockMvc.perform(post("/api/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").value("admin-token"))
                .andExpect(jsonPath("$.data.role").value("ADMIN"));
    }

    @Test
    void adminLogoutReturnsOk() throws Exception {
        mockMvc.perform(post("/api/admin/logout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void loginMissingUsernameReturnsParamError() throws Exception {
        mockMvc.perform(post("/api/visitor/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }
}
