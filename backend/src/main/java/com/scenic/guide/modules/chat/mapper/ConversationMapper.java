package com.scenic.guide.modules.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scenic.guide.modules.chat.entity.Conversation;
import org.apache.ibatis.annotations.Mapper;

/**
 * conversation 表 Mapper。
 */
@Mapper
public interface ConversationMapper extends BaseMapper<Conversation> {
}
