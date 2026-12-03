package com.scenic.guide.modules.admin.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.admin.dto.PasswordChangeRequest;
import com.scenic.guide.modules.admin.dto.ProfileData;
import com.scenic.guide.modules.admin.entity.AdminUser;
import com.scenic.guide.modules.admin.entity.VisitorUser;
import com.scenic.guide.modules.admin.mapper.AdminUserMapper;
import com.scenic.guide.modules.admin.mapper.VisitorUserMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountServiceTest {

    private static final String OLD_HASH = "$2b$10$ReLln6XwGGlwyi5scr/iiusRaN5jpOKkfEoXqLsF9VTk/d7qGwdiO";

    private VisitorUserMapper visitorUserMapper;
    private AdminUserMapper adminUserMapper;
    private PasswordEncoder passwordEncoder;
    private AccountService accountService;

    @BeforeEach
    void setUp() {
        visitorUserMapper = mock(VisitorUserMapper.class);
        adminUserMapper = mock(AdminUserMapper.class);
        passwordEncoder = mock(PasswordEncoder.class);
        accountService = new AccountService(visitorUserMapper, adminUserMapper, passwordEncoder);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String username, String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    private VisitorUser visitor() {
        VisitorUser user = new VisitorUser();
        user.setId(1L);
        user.setUsername("visitor01");
        user.setPasswordHash(OLD_HASH);
        user.setEnabled(1);
        user.setCreatedAt(LocalDateTime.now());
        return user;
    }

    private PasswordChangeRequest passwordRequest(String oldPassword, String newPassword) {
        PasswordChangeRequest request = new PasswordChangeRequest();
        request.setOldPassword(oldPassword);
        request.setNewPassword(newPassword);
        return request;
    }

    @Test
    void profileReturnsVisitor() {
        loginAs("visitor01", "VISITOR");
        when(visitorUserMapper.selectOne(any())).thenReturn(visitor());

        ProfileData data = accountService.profile();

        assertEquals("visitor01", data.getUsername());
        assertEquals("VISITOR", data.getRole());
    }

    @Test
    void profileReturnsAdminRole() {
        loginAs("operator01", "OPERATOR");
        AdminUser admin = new AdminUser();
        admin.setId(2L);
        admin.setUsername("operator01");
        admin.setRole("OPERATOR");
        admin.setPasswordHash(OLD_HASH);
        admin.setEnabled(1);
        when(adminUserMapper.selectOne(any())).thenReturn(admin);

        ProfileData data = accountService.profile();

        assertEquals("operator01", data.getUsername());
        assertEquals("OPERATOR", data.getRole());
    }

    @Test
    void changePasswordRejectsWrongOldPassword() {
        loginAs("visitor01", "VISITOR");
        when(visitorUserMapper.selectOne(any())).thenReturn(visitor());
        when(passwordEncoder.matches("wrong", OLD_HASH)).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> accountService.changePassword(passwordRequest("wrong", "newpass123")));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
        verify(visitorUserMapper, never()).updateById(any(VisitorUser.class));
    }

    @Test
    void changePasswordRejectsSamePassword() {
        loginAs("visitor01", "VISITOR");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> accountService.changePassword(passwordRequest("samepass", "samepass")));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
    }

    @Test
    void changePasswordUpdatesHash() {
        loginAs("visitor01", "VISITOR");
        when(visitorUserMapper.selectOne(any())).thenReturn(visitor());
        when(passwordEncoder.matches("oldpass", OLD_HASH)).thenReturn(true);
        when(passwordEncoder.encode("newpass123")).thenReturn("new-hash");

        accountService.changePassword(passwordRequest("oldpass", "newpass123"));

        verify(visitorUserMapper).updateById(any(VisitorUser.class));
    }
}
