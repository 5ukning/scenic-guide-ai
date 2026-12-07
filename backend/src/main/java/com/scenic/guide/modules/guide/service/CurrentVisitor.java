package com.scenic.guide.modules.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.admin.entity.VisitorUser;
import com.scenic.guide.modules.admin.mapper.VisitorUserMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * 从 JWT 认证信息解析当前游客账号 ID。
 *
 * <p>Token 的 subject 是账号名（见 JwtUtil），导览链路的表都要 visitor_user.id，
 * 这里统一做一次转换，避免各 service 重复查询。</p>
 */
@Component
public class CurrentVisitor {

    private final VisitorUserMapper visitorUserMapper;

    public CurrentVisitor(VisitorUserMapper visitorUserMapper) {
        this.visitorUserMapper = visitorUserMapper;
    }

    /** 当前登录游客的 visitor_user.id；管理员账号走导览接口时按未登录处理。 */
    public Long requireVisitorId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "未登录");
        }
        VisitorUser user = visitorUserMapper.selectOne(new LambdaQueryWrapper<VisitorUser>()
                .eq(VisitorUser::getUsername, authentication.getName()));
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "当前账号不是游客账号，无法使用导览");
        }
        return user.getId();
    }
}
