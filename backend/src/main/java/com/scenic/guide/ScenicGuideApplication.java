package com.scenic.guide;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan(basePackages = "com.scenic.guide.modules", markerInterface = BaseMapper.class)
public class ScenicGuideApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScenicGuideApplication.class, args);
    }
}
