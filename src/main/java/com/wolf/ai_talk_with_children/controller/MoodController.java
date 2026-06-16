package com.wolf.ai_talk_with_children.controller;

import cn.hutool.core.bean.BeanUtil;
import com.wolf.ai_talk_with_children.common.ResultUtils;
import com.wolf.ai_talk_with_children.pojo.entity.EmotionRatio;
import com.mybatisflex.core.query.QueryWrapper;
import com.wolf.ai_talk_with_children.common.BaseResponse;
import com.wolf.ai_talk_with_children.pojo.dto.mood.MoodDto;
import com.wolf.ai_talk_with_children.pojo.vo.EmotionRatioVo;
import com.wolf.ai_talk_with_children.service.EmotionRatioService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;


@RestController
@RequestMapping("/ratio")
@RequiredArgsConstructor
public class MoodController {

    private final EmotionRatioService emotionRatioService;

    @GetMapping("/getByTime")
    public BaseResponse<EmotionRatioVo> getMoodRatio(MoodDto moodDto) {
        LocalDateTime startTime = moodDto.getStartTime().plusHours(1);
        LocalDateTime endTime = moodDto.getEndTime().plusHours(1);
        EmotionRatio one = emotionRatioService.getOne(new QueryWrapper()
                .eq(EmotionRatio::getTimeDimension, moodDto.getTimeDimension())
                .le(EmotionRatio::getCreateTime, endTime)
                .ge(EmotionRatio::getCreateTime, startTime)
                .eq(EmotionRatio::getUserId, 1L));
        EmotionRatioVo emotionRatioVo = BeanUtil.copyProperties(one, EmotionRatioVo.class);
        return ResultUtils.success(emotionRatioVo);
    }
}
