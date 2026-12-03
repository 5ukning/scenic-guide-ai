package com.scenic.guide.modules.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scenic.guide.modules.chat.entity.Message;
import org.apache.ibatis.annotations.Mapper;

/**
 * message 表 Mapper。
 */
@Mapper
public interface MessageMapper extends BaseMapper<Message> {
}
