package com.wolf.ai_talk_with_children.pojo.dto.song;

import lombok.Data;

/**
 * 歌曲查询请求DTO（支持分页、模糊查询）
 *
 * @author 豆包编程助手
 * @since 2025-12-20
 */
@Data
public class SongQueryDTO {

    /**
     * 歌曲名称（模糊查询）
     */
    private String name;

    /**
     * 歌手名称（模糊查询）
     */
    private String singerName;

    /**
     * 页码（默认第1页）
     */
    private Integer pageNum = 1;

    /**
     * 每页条数（默认10条）
     */
    private Integer pageSize = 10;
}