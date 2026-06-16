package com.wolf.ai_talk_with_children.controller;

import cn.hutool.core.bean.BeanUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.wolf.ai_talk_with_children.common.BaseResponse;
import com.wolf.ai_talk_with_children.common.ResultUtils;
import com.wolf.ai_talk_with_children.pojo.dto.MedicalHistory.MedicalHistoryDto;
import com.wolf.ai_talk_with_children.pojo.dto.MedicalHistory.MedicalHistoryUpdateDto;
import com.wolf.ai_talk_with_children.pojo.entity.MedicalHistory;
import com.wolf.ai_talk_with_children.pojo.vo.MedicalHistoryVo;
import com.wolf.ai_talk_with_children.service.MedicalHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/medicalHistory")
@RequiredArgsConstructor
public class MedicalHistoryController {

    private final MedicalHistoryService medicalHistoryService;

    @PostMapping("/add")
    public BaseResponse<Long> addMedicalHistory(@RequestBody MedicalHistoryDto medicalHistoryDto) {
        MedicalHistory medicalHistory = MedicalHistory.builder()
                .userId(1L)
                .diseaseType(medicalHistoryDto.getDiseaseType())
                .content(medicalHistoryDto.getContent()).build();
        medicalHistoryService.save(medicalHistory);
        return ResultUtils.success(medicalHistory.getId());
    }

    @DeleteMapping("/delete")
    public BaseResponse<Boolean> deleteMedicalHistory(@RequestParam Long id) {
        return ResultUtils.success(medicalHistoryService.removeById(id));
    }

    @PutMapping("/update")
    public BaseResponse<Boolean> updateMedicalHistory(@RequestBody MedicalHistoryUpdateDto medicalHistoryUpdateDto) {
        MedicalHistory byId = medicalHistoryService.getById(medicalHistoryUpdateDto.getId());
        byId.setContent(medicalHistoryUpdateDto.getContent());
        return ResultUtils.success(medicalHistoryService.updateById(byId));
    }

    @GetMapping("/list")
    public BaseResponse<List<MedicalHistoryVo>> listMedicalHistory() {
        List<MedicalHistory> list = medicalHistoryService.list(new QueryWrapper()
                .eq(MedicalHistory::getUserId, 1L));
        return ResultUtils.success(list
                .stream()
                .map(item -> BeanUtil.copyProperties(item, MedicalHistoryVo.class))
                .toList());
    }
}
