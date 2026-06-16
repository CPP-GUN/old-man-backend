package com.wolf.ai_talk_with_children.mapper;

import com.mybatisflex.core.BaseMapper;
import com.wolf.ai_talk_with_children.pojo.entity.ChatDialogue;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChatMapper extends BaseMapper<ChatDialogue> {
}
