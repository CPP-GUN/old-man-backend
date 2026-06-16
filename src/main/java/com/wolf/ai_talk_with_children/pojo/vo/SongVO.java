package com.wolf.ai_talk_with_children.pojo.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 歌曲信息返回VO
 *
 * @author 豆包编程助手
 * @since 2025-12-20
 */
@Data
public class SongVO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 歌曲访问完整URL
     */
    private String accessUrl;

    /**
     * 歌曲封面
     */
    private String songAvatar;

    /**
     * 文件大小（字节）
     */
    private Long fileSize;

    /**
     * 歌曲名称
     */
    private String name;

    /**
     * 歌手名称
     */
    private String singerName;

    /**
     * 上传时间（创建时间）
     */
    private LocalDateTime createTime;

    /**
     * 备注信息
     */
    private String remark;
}