package com.scenic.guide.modules.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.admin.dto.LoginData;
import com.scenic.guide.modules.admin.dto.LoginRequest;
import com.scenic.guide.modules.admin.entity.AdminUser;
import com.scenic.guide.modules.admin.entity.VisitorUser;
import com.scenic.guide.modules.admin.mapper.AdminUserMapper;
import com.scenic.guide.modules.admin.mapper.VisitorUserMapper;
import com.scenic.guide.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 登录 / 退出业务逻辑。账号不存在、密码错误、账号停用统一返回「账号或密码错误」，
 * 不区分具体原因，避免账号状态被探测（对齐 doc/07-安全与权限设计）。
 */
@Service
public class AuthService {

    /** 游客登录返回的角色标识，前端据此分流（VISITOR_ROLES）。 */
    public static final String ROLE_VISITOR = "VISITOR";

    private final VisitorUserMapper visitorUserMapper;
    private final AdminUserMapper adminUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(VisitorUserMapper visitorUserMapper, AdminUserMapper adminUserMapper,
            PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.visitorUserMapper = visitorUserMapper;
        this.adminUserMapper = adminUserMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    /** 游客登录：校验 visitor_user，签发 role=VISITOR 的 JWT。 */
    public LoginData visitorLogin(LoginRequest request) {
        VisitorUser user = visitorUserMapper.selectOne(
                new LambdaQueryWrapper<VisitorUser>().eq(VisitorUser::getUsername, request.getUsername()));
        if (user == null
                || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())
                || !Integer.valueOf(1).equals(user.getEnabled())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号或密码错误");
        }
        String token = jwtUtil.generateToken(user.getUsername(), ROLE_VISITOR);
        return new LoginData(token, (int) JwtUtil.EXPIRES_IN_SECONDS, ROLE_VISITOR);
    }

    /** 管理员登录：校验 admin_user，签发 role=admin_user.role 的 JWT。 */
    public LoginData adminLogin(LoginRequest request) {
        AdminUser user = adminUserMapper.selectOne(
                new LambdaQueryWrapper<AdminUser>().eq(AdminUser::getUsername, request.getUsername()));
        if (user == null
                || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())
                || !Integer.valueOf(1).equals(user.getEnabled())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号或密码错误");
        }
        String token = jwtUtil.generateToken(user.getUsername(), user.getRole());
        return new LoginData(token, (int) JwtUtil.EXPIRES_IN_SECONDS, user.getRole());
    }

    /** 管理员登出：无状态 JWT，服务端无会话可清理，登出由前端清除本地 token 完成。 */
    public void logout() {
    }
}
