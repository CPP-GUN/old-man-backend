package com.wolf.ai_talk_with_children.mapper;

import com.mybatisflex.core.BaseMapper;
import com.wolf.ai_talk_with_children.pojo.entity.MedicalHistory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户病史记录 Mapper 接口
 * 继承 BaseMapper 获得 MyBatis Flex 内置的 CRUD 方法
 */
@Mapper // 标识为 MyBatis Mapper 组件，Spring 自动扫描
public interface MedicalHistoryMapper extends BaseMapper<MedicalHistory> {

}