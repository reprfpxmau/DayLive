package com.aidiary.diary.mapper;

import com.aidiary.diary.dto.DiaryQueryDTO;
import com.aidiary.diary.vo.DiaryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DiaryMapper {

    // 根据用户ID查询日记列表
    List<DiaryVO> selectDiariesPage(@Param("query") DiaryQueryDTO query,
                                    @Param("userId") Long userId);
}
