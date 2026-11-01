package com.aidiary.diary.mapper;

import com.aidiary.diary.dto.DiaryQueryDTO;
import com.aidiary.diary.entity.Diary;
import com.aidiary.diary.vo.DiaryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface DiaryMapper {

    // 根据用户ID查询日记列表
    List<DiaryVO> selectDiariesPage(@Param("query") DiaryQueryDTO query,
                                    @Param("userId") Long userId);
    // 根据日期
    Diary selectByDate(@Param("userId") Long userId,
                       @Param("diaryDate") LocalDate diaryDate);
}
