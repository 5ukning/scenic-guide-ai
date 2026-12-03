package com.scenic.guide.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.common.Result;
import com.scenic.guide.security.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;

/**
 * 无状态 JWT 鉴权配置。
 *
 * <p>约定：业务错误统一以 HTTP 200 + {@link Result#getCode()} 表达（与 GlobalExceptionHandler 一致），
 * 鉴权失败（未登录 401 / 越权 403）同样返回 HTTP 200，前端按 Result.code 处理。</p>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter, ObjectMapper objectMapper) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.objectMapper = objectMapper;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/visitor/login", "/api/admin/login").permitAll()
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                // 问答欢迎语：契约未标鉴权，游客未登录也可获取
                .requestMatchers("/api/chat/welcome").permitAll()
                // 路线推荐/标签/详情为公开只读；增删改供 M5 后台调用，限管理端角色
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/route/**").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/route")
                        .hasAnyRole("ADMIN", "OPERATOR")
                .requestMatchers(org.springframework.http.HttpMethod.PUT, "/api/route/**")
                        .hasAnyRole("ADMIN", "OPERATOR")
                .requestMatchers(org.springframework.http.HttpMethod.DELETE, "/api/route/**")
                        .hasAnyRole("ADMIN", "OPERATOR")
                .requestMatchers("/api/admin/**", "/api/knowledge/**").hasAnyRole("ADMIN", "OPERATOR")
                // 统计为后台运营数据，限管理端角色；评价接口走默认登录校验
                .requestMatchers("/api/stats/**").hasAnyRole("ADMIN", "OPERATOR")
                        .anyRequest().authenticated())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, authException) ->
                                writeError(response, ErrorCode.UNAUTHORIZED))
                        .accessDeniedHandler((request, response, accessDeniedException) ->
                                writeError(response, ErrorCode.FORBIDDEN)))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private void writeError(HttpServletResponse response, ErrorCode errorCode) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), Result.fail(errorCode));
    }
}
