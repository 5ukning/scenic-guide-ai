package com.scenic.guide.modules.admin.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.admin.dto.LoginData;
import com.scenic.guide.modules.admin.dto.LoginRequest;
import com.scenic.guide.modules.admin.entity.AdminUser;
import com.scenic.guide.modules.admin.entity.VisitorUser;
import com.scenic.guide.modules.admin.mapper.AdminUserMapper;
import com.scenic.guide.modules.admin.mapper.VisitorUserMapper;
import com.scenic.guide.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private static final String HASH = "$2b$10$ReLln6XwGGlwyi5scr/iiusRaN5jpOKkfEoXqLsF9VTk/d7qGwdiO";

    private VisitorUserMapper visitorUserMapper;
    private AdminUserMapper adminUserMapper;
    private PasswordEncoder passwordEncoder;
    private JwtUtil jwtUtil;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        visitorUserMapper = mock(VisitorUserMapper.class);
        adminUserMapper = mock(AdminUserMapper.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtUtil = mock(JwtUtil.class);
        authService = new AuthService(visitorUserMapper, adminUserMapper, passwordEncoder, jwtUtil);
    }

    private LoginRequest request(String username, String password) {
        LoginRequest request = new LoginRequest();
        request.setUsername(username);
        request.setPassword(password);
        return request;
    }

    private VisitorUser visitorUser() {
        VisitorUser user = new VisitorUser();
        user.setId(1L);
        user.setUsername("visitor01");
        user.setPasswordHash(HASH);
        user.setEnabled(1);
        return user;
    }

    @Test
    void visitorLoginSuccess() {
        when(visitorUserMapper.selectOne(any())).thenReturn(visitorUser());
        when(passwordEncoder.matches("123456", HASH)).thenReturn(true);
        when(jwtUtil.generateToken("visitor01", "VISITOR")).thenReturn("jwt-token");

        LoginData data = authService.visitorLogin(request("visitor01", "123456"));

        assertEquals("jwt-token", data.getToken());
        assertEquals("VISITOR", data.getRole());
        assertEquals(7200, data.getExpiresIn());
    }

    @Test
    void visitorLoginWrongPassword() {
        when(visitorUserMapper.selectOne(any())).thenReturn(visitorUser());
        when(passwordEncoder.matches("wrong", HASH)).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.visitorLogin(request("visitor01", "wrong")));

        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    void visitorLoginUnknownAccount() {
        when(visitorUserMapper.selectOne(any())).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.visitorLogin(request("nobody", "123456")));

        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    void adminLoginReturnsRole() {
        AdminUser admin = new AdminUser();
        admin.setId(1L);
        admin.setUsername("admin");
        admin.setPasswordHash(HASH);
        admin.setRole("ADMIN");
        admin.setEnabled(1);
        when(adminUserMapper.selectOne(any())).thenReturn(admin);
        when(passwordEncoder.matches("123456", HASH)).thenReturn(true);
        when(jwtUtil.generateToken("admin", "ADMIN")).thenReturn("admin-token");

        LoginData data = authService.adminLogin(request("admin", "123456"));

        assertEquals("admin-token", data.getToken());
        assertEquals("ADMIN", data.getRole());
    }

    @Test
    void adminLoginDisabledAccount() {
        AdminUser admin = new AdminUser();
        admin.setId(1L);
        admin.setUsername("admin");
        admin.setPasswordHash(HASH);
        admin.setRole("ADMIN");
        admin.setEnabled(0);
        when(adminUserMapper.selectOne(any())).thenReturn(admin);
        when(passwordEncoder.matches("123456", HASH)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.adminLogin(request("admin", "123456")));

        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }
}
