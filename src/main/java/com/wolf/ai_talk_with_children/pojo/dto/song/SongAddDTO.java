package com.wolf.ai_talk_with_children.pojo.dto.song;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 新增歌曲请求DTO
 *
 * @author 豆包编程助手
 * @since 2025-12-20
 */
@Data
public class SongAddDTO {

    /**
     * 歌曲访问完整URL
     */
    @NotBlank(message = "歌曲访问URL不能为空")
    private String accessUrl;

    /**
     * 文件大小（字节）
     */
    @NotNull(message = "文件大小不能为空")
    private Long fileSize;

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

    /**
     * 歌曲封面
     */
    private String songAvatar;
}