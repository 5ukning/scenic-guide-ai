package com.scenic.guide.modules.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.admin.dto.PasswordChangeRequest;
import com.scenic.guide.modules.admin.dto.ProfileData;
import com.scenic.guide.modules.admin.entity.AdminUser;
import com.scenic.guide.modules.admin.entity.VisitorUser;
import com.scenic.guide.modules.admin.mapper.AdminUserMapper;
import com.scenic.guide.modules.admin.mapper.VisitorUserMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 账号资料与修改密码：游客账号落在 visitor_user，管理员账号落在 admin_user，
 * 由 JWT 中的角色声明决定操作哪张表。
 */
@Service
public class AccountService {

    private static final String ROLE_VISITOR = "VISITOR";

    private final VisitorUserMapper visitorUserMapper;
    private final AdminUserMapper adminUserMapper;
    private final PasswordEncoder passwordEncoder;

    public AccountService(VisitorUserMapper visitorUserMapper, AdminUserMapper adminUserMapper,
            PasswordEncoder passwordEncoder) {
        this.visitorUserMapper = visitorUserMapper;
        this.adminUserMapper = adminUserMapper;
        this.passwordEncoder = passwordEncoder;
    }

    /** 当前登录账号资料；账号已被停用或删除时按未登录处理。 */
    public ProfileData profile() {
        LoginContext context = currentContext();
        if (ROLE_VISITOR.equals(context.role())) {
            VisitorUser user = visitorUserMapper.selectOne(
                    new LambdaQueryWrapper<VisitorUser>().eq(VisitorUser::getUsername, context.username()));
            if (user == null) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号不存在");
            }
            return new ProfileData(user.getUsername(), context.role(), user.getCreatedAt());
        }
        AdminUser user = adminUserMapper.selectOne(
                new LambdaQueryWrapper<AdminUser>().eq(AdminUser::getUsername, context.username()));
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号不存在");
        }
        return new ProfileData(user.getUsername(), user.getRole(), user.getCreatedAt());
    }

    /** 修改密码：原密码校验通过后写入新的 BCrypt 摘要。 */
    public void changePassword(PasswordChangeRequest request) {
        LoginContext context = currentContext();
        String oldPassword = request.getOldPassword();
        String newPassword = request.getNewPassword();
        if (oldPassword.equals(newPassword)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "新密码不能与原密码相同");
        }
        if (ROLE_VISITOR.equals(context.role())) {
            VisitorUser user = visitorUserMapper.selectOne(
                    new LambdaQueryWrapper<VisitorUser>().eq(VisitorUser::getUsername, context.username()));
            if (user == null) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号不存在");
            }
            if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
                throw new BusinessException(ErrorCode.PARAM_ERROR, "原密码不正确");
            }
            user.setPasswordHash(passwordEncoder.encode(newPassword));
            visitorUserMapper.updateById(user);
            return;
        }
        AdminUser user = adminUserMapper.selectOne(
                new LambdaQueryWrapper<AdminUser>().eq(AdminUser::getUsername, context.username()));
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号不存在");
        }
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "原密码不正确");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        adminUserMapper.updateById(user);
    }

    // ---------- 内部逻辑 ----------

    private LoginContext currentContext() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication == null ? null : authentication.getName();
        if (!StringUtils.hasText(username)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "请先登录");
        }
        String role = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .findFirst()
                .orElse(ROLE_VISITOR);
        return new LoginContext(username, role);
    }

    private record LoginContext(String username, String role) {
    }
}
