package com.wolf.ai_talk_with_children.mapper;

import com.mybatisflex.core.BaseMapper;
import com.wolf.ai_talk_with_children.pojo.entity.ChatHistory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 对话历史 映射层。
 *
 */
@Mapper
public interface ChatHistoryMapper extends BaseMapper<ChatHistory> {

}
