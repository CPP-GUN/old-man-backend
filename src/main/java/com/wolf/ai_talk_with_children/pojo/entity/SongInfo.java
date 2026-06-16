package com.wolf.ai_talk_with_children.pojo.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 歌曲信息实体类（对应song_info表）
 *
 * @author 豆包编程助手
 * @since 2025-12-20
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table("song_info") // 映射数据库表名song_info
public class SongInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（自增）
     */
    @Id // 标记为主键，MyBatis Flex默认支持自增主键
    private Long id;

    /**
     * 歌曲访问完整URL（如：http://localhost:8080/song/xxx.mp3）
     */
    private String accessUrl;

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
    @Column(value = "create_time", onInsertValue = "now()") // 显式指定列名（可选，因驼峰自动映射可省略）
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @Column(value = "update_time", onInsertValue = "now()", onUpdateValue = "now()") // 显式指定列名（可选）
    private LocalDateTime updateTime;

    /**
     * 备注信息
     */
    private String remark;

    /**
     * 歌曲封面
     */
    private String songAvatar;

    /**
     * 逻辑删除：0=正常（默认），1=删除
     * MyBatis Flex的@LogicDelete注解会自动处理逻辑删除的查询与更新
     */
    @Column(isLogicDelete = true) // value为正常状态值，delval为删除状态值
    private Integer isDeleted;
}