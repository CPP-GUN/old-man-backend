package com.wolf.ai_talk_with_children.controller;

import com.mybatisflex.core.paginate.Page;
import com.wolf.ai_talk_with_children.common.BaseResponse;
import com.wolf.ai_talk_with_children.common.ResultUtils;
import com.wolf.ai_talk_with_children.exception.BusinessException;
import com.wolf.ai_talk_with_children.pojo.dto.song.SongAddDTO;
import com.wolf.ai_talk_with_children.pojo.dto.song.SongQueryDTO;
import com.wolf.ai_talk_with_children.pojo.dto.song.SongUpdateDTO;
import com.wolf.ai_talk_with_children.pojo.vo.SongResponse;
import com.wolf.ai_talk_with_children.pojo.vo.SongVO;
import com.wolf.ai_talk_with_children.service.ISongInfoService;
import com.wolf.ai_talk_with_children.utils.FileStorageUtil;
import com.wolf.ai_talk_with_children.utils.ImageFileValidator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;

import static com.wolf.ai_talk_with_children.exception.ErrorCode.OPERATION_ERROR;

/**
 * 歌曲上传与获取地址接口控制器
 */
@RestController
@RequestMapping("/song")
@RequiredArgsConstructor
public class SongController {

    private final ISongInfoService songInfoService;

    private final FileStorageUtil fileStorageUtil;

    // 1. 常见音频文件后缀名（小写）
    private static final Set<String> AUDIO_SUFFIXES = new HashSet<>(Arrays.asList(
            "mp3", "wav", "flac", "aac", "ogg", "wma", "m4a", "amr"
    ));


    @PostMapping("/upload")
    public BaseResponse<SongResponse> uploadSong(@RequestParam("file") MultipartFile file) {

        // 1. 校验文件是否为空
        if (file.isEmpty()) {
            throw new IllegalArgumentException("上传的文件不能为空");
        }

        // 2. 校验文件格式
        if (!isAudioBySuffix(file)) {
            throw new IllegalArgumentException("上传的文件格式不正确");
        }

        try {
            String songPath = fileStorageUtil.saveSongFile(file.getOriginalFilename(), file.getBytes());
            return ResultUtils.success(new SongResponse(songPath, file.getSize()));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private boolean isAudioBySuffix(MultipartFile file) {
        String originalFilename = file.getOriginalFilename().toLowerCase();
        String suffix = originalFilename.substring(originalFilename.lastIndexOf(".") + 1);
        return AUDIO_SUFFIXES.contains(suffix);
    }

    /**
     * 新增歌曲
     *
     * @param songAddDTO 新增参数
     * @return 歌曲ID
     */
    @PostMapping("/add")
    public BaseResponse<Long> addSong(@Valid @RequestBody SongAddDTO songAddDTO) {
        Long songId = songInfoService.addSong(songAddDTO);
        return ResultUtils.success(songId);
    }

    /**
     * 根据ID删除歌曲（逻辑删除）
     *
     * @param id 歌曲ID
     * @return 操作结果
     */
    @DeleteMapping("/delete/{id}")
    public BaseResponse<Boolean> deleteSongById(@PathVariable Long id) {
        boolean success = songInfoService.deleteSongById(id);
        if (success) {
            return ResultUtils.success(true);
        } else {
            throw new BusinessException(OPERATION_ERROR);
        }
    }

    /**
     * 修改歌曲信息
     *
     * @param songUpdateDTO 修改参数
     * @return 操作结果
     */
    @PutMapping("/update")
    public BaseResponse<Boolean> updateSong(@Valid @RequestBody SongUpdateDTO songUpdateDTO) {
        boolean success = songInfoService.updateSong(songUpdateDTO);
        if (success) {
            return ResultUtils.success(true);
        } else {
            throw new BusinessException(OPERATION_ERROR);
        }
    }

    /**
     * 根据ID查询歌曲详情
     *
     * @param id 歌曲ID
     * @return 歌曲详情
     */
    @GetMapping("/detail/{id}")
    public BaseResponse<SongVO> getSongById(@PathVariable Long id) {
        SongVO songVO = songInfoService.getSongById(id);
        if (songVO != null) {
            return ResultUtils.success(songVO);
        } else {
            throw new BusinessException(OPERATION_ERROR);
        }
    }

    /**
     * 分页查询歌曲列表
     *
     * @param songQueryDTO 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    public BaseResponse<Page<SongVO>> pageSong(SongQueryDTO songQueryDTO) {
        Page<SongVO> songVOPage = songInfoService.pageSong(songQueryDTO);
        return ResultUtils.success(songVOPage);
    }

    /**
     * 条件查询歌曲列表（不分页）
     *
     * @param songQueryDTO 查询参数
     * @return 歌曲列表
     */
    @GetMapping("/list")
    public BaseResponse<List<SongVO>> listSong(SongQueryDTO songQueryDTO) {
        List<SongVO> songVOList = songInfoService.listSong(songQueryDTO);
        return ResultUtils.success(songVOList);
    }

    @PostMapping("/image")
    public BaseResponse<String> uploadImage(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()){
            throw new IllegalArgumentException("上传的文件不能为空");
        }
        if (!ImageFileValidator.isValidImage(file)) {
            throw new IllegalArgumentException("上传的文件格式不支持");
        }
        try {
            String imagePath = fileStorageUtil.saveImageFile(file.getOriginalFilename(), file.getBytes());
            return ResultUtils.success(imagePath);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}