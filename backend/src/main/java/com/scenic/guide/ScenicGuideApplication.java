package com.scenic.guide;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * 排除 {@link UserDetailsServiceAutoConfiguration}：项目使用自定义 JWT 无状态鉴权，
 * 不需要 Spring Security 默认的内存用户与临时密码，避免启动时打印
 * 「Using generated security password」的 WARN 干扰日志。
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@MapperScan(basePackages = "com.scenic.guide.modules", markerInterface = BaseMapper.class)
public class ScenicGuideApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScenicGuideApplication.class, args);
    }
}
