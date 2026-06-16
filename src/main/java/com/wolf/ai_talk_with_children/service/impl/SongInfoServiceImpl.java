package com.wolf.ai_talk_with_children.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.wolf.ai_talk_with_children.mapper.SongInfoMapper;
import com.wolf.ai_talk_with_children.pojo.dto.song.SongAddDTO;
import com.wolf.ai_talk_with_children.pojo.dto.song.SongQueryDTO;
import com.wolf.ai_talk_with_children.pojo.dto.song.SongUpdateDTO;
import com.wolf.ai_talk_with_children.pojo.entity.SongInfo;
import com.wolf.ai_talk_with_children.pojo.vo.SongVO;
import com.wolf.ai_talk_with_children.service.ISongInfoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;


/**
 * 歌曲信息服务实现类
 *
 * @author 豆包编程助手
 * @since 2025-12-20
 */
@Service
@RequiredArgsConstructor
public class SongInfoServiceImpl extends ServiceImpl<SongInfoMapper, SongInfo> implements ISongInfoService {

    private final SongInfoMapper songInfoMapper;

    /**
     * 新增歌曲
     */
    @Override
    public Long addSong(SongAddDTO songAddDTO) {
        // DTO 转 实体类
        SongInfo songInfo = new SongInfo();
        BeanUtil.copyProperties(songAddDTO, songInfo);
        // 插入数据库（MyBatis Flex的BaseMapper提供insert方法）
        songInfoMapper.insert(songInfo);
        // 返回自增主键ID
        return songInfo.getId();
    }

    /**
     * 根据ID逻辑删除歌曲
     */
    @Override
    public boolean deleteSongById(Long id) {
        // MyBatis Flex的@LogicDelete注解会自动处理逻辑删除（更新is_deleted=1）
        return songInfoMapper.deleteById(id) > 0;
    }

    /**
     * 修改歌曲信息
     */
    @Override
    public boolean updateSong(SongUpdateDTO songUpdateDTO) {
        // 先查询歌曲是否存在
        SongInfo existingSong = songInfoMapper.selectOneById(songUpdateDTO.getId());
        if (existingSong == null) {
            return false;
        }
        // 复制修改的字段（仅复制名称、歌手、备注）
        existingSong.setName(songUpdateDTO.getName());
        existingSong.setSingerName(songUpdateDTO.getSingerName());
        existingSong.setRemark(songUpdateDTO.getRemark());
        // 更新数据库
        return songInfoMapper.update(existingSong) > 0;
    }

    /**
     * 根据ID查询歌曲详情
     */
    @Override
    public SongVO getSongById(Long id) {
        SongInfo songInfo = songInfoMapper.selectOneById(id);
        if (songInfo == null) {
            return null;
        }
        // 实体类 转 VO
        SongVO songVO = new SongVO();
        BeanUtil.copyProperties(songInfo, songVO);
        return songVO;
    }

    /**
     * 分页查询歌曲列表
     */

    @Override
    public Page<SongVO> pageSong(SongQueryDTO songQueryDTO) {
        return null;
    }

    /**
     * 条件查询歌曲列表（不分页）
     */
    @Override
    public List<SongVO> listSong(SongQueryDTO songQueryDTO) {
        List<SongInfo> list = list();
        ArrayList<SongVO> songVOS = new ArrayList<>();
        for (SongInfo songInfo : list) {
            SongVO songVO = BeanUtil.copyProperties(songInfo, SongVO.class);
            songVOS.add(songVO);
        }
        return songVOS;
    }
}