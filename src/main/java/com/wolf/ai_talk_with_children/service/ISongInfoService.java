package com.wolf.ai_talk_with_children.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.service.IService;
import com.wolf.ai_talk_with_children.pojo.dto.song.SongAddDTO;
import com.wolf.ai_talk_with_children.pojo.dto.song.SongQueryDTO;
import com.wolf.ai_talk_with_children.pojo.dto.song.SongUpdateDTO;
import com.wolf.ai_talk_with_children.pojo.entity.SongInfo;
import com.wolf.ai_talk_with_children.pojo.vo.SongVO;

import java.util.List;

/**
 * 歌曲信息服务接口
 *
 * @author 豆包编程助手
 * @since 2025-12-20
 */
public interface ISongInfoService extends IService<SongInfo> {

    /**
     * 新增歌曲
     *
     * @param songAddDTO 新增歌曲参数
     * @return 新增后的歌曲ID
     */
    Long addSong(SongAddDTO songAddDTO);

    /**
     * 根据ID删除歌曲（逻辑删除）
     *
     * @param id 歌曲主键ID
     * @return 是否删除成功
     */
    boolean deleteSongById(Long id);

    /**
     * 修改歌曲信息
     *
     * @param songUpdateDTO 修改歌曲参数
     * @return 是否修改成功
     */
    boolean updateSong(SongUpdateDTO songUpdateDTO);

    /**
     * 根据ID查询歌曲详情
     *
     * @param id 歌曲主键ID
     * @return 歌曲详情VO
     */
    SongVO getSongById(Long id);

    /**
     * 分页查询歌曲列表
     *
     * @param songQueryDTO 查询参数
     * @return 分页结果
     */
    Page<SongVO> pageSong(SongQueryDTO songQueryDTO);

    /**
     * 条件查询歌曲列表（不分页）
     *
     * @param songQueryDTO 查询参数
     * @return 歌曲列表VO
     */
    List<SongVO> listSong(SongQueryDTO songQueryDTO);
}