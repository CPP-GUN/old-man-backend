package com.wolf.ai_talk_with_children.pojo.dto.song;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 修改歌曲请求DTO
 *
 * @author 豆包编程助手
 * @since 2025-12-20
 */
@Data
public class SongUpdateDTO {

    /**
     * 歌曲主键ID
     */
    @NotNull(message = "歌曲ID不能为空")
    private Long id;

    /**
     * 歌曲名称
     */
    @NotBlank(message = "歌曲名称不能为空")
    private String name;

    /**
     * 歌手名称
     */
    private String singerName = "";

    /**
     * 备注信息
     */
    private String remark = "";
}