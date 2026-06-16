package com.wolf.ai_talk_with_children.controller;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson.JSON;
import com.mybatisflex.core.query.QueryWrapper;
import com.wolf.ai_talk_with_children.common.BaseResponse;
import com.wolf.ai_talk_with_children.common.ResultUtils;
import com.wolf.ai_talk_with_children.pojo.entity.WrestlingRecord;
import com.wolf.ai_talk_with_children.pojo.vo.WrestlingRecordVo;
import com.wolf.ai_talk_with_children.service.FallService;
import com.wolf.ai_talk_with_children.websocket.ClientWebSocketHandler;
import com.wolf.ai_talk_with_children.websocket.ClientWebSocketInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/fall")
@Slf4j
@RequiredArgsConstructor
public class FallController {

    private final FallService fallService;

    @PostMapping("/warn")
    public BaseResponse<Boolean> warn(@RequestParam Long userId) {
        WrestlingRecord build = WrestlingRecord.builder().userId(userId).build();
        fallService.save(build);
        ClientWebSocketHandler.broadcastToClients(JSON.toJSONString(new ClientWebSocketInfo(build.getId(),1, "⚠️ 检测到老人摔倒，请及时处理")));
        log.info("⚠️ fall detected for userId: {}", userId);
        return ResultUtils.success(true);
    }

    @GetMapping("/list")
    public BaseResponse<List<WrestlingRecordVo>> list() {
        ArrayList<WrestlingRecordVo> wrestlingRecordVos = new ArrayList<>();
        List<WrestlingRecord> list = fallService.list(new QueryWrapper().eq(WrestlingRecord::getUserId, 1L));
        if (list.isEmpty()){
            return ResultUtils.success(Collections.emptyList());
        }
        for (WrestlingRecord record : list) {
            WrestlingRecordVo wrestlingRecordVo = BeanUtil.copyProperties(record, WrestlingRecordVo.class);
            wrestlingRecordVos.add(wrestlingRecordVo);
        }
        return ResultUtils.success(wrestlingRecordVos);
    }
}
