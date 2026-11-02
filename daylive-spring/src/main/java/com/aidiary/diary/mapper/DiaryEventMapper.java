package com.aidiary.diary.mapper;

import com.aidiary.diary.entity.DiaryEvent;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface DiaryEventMapper {


    /**
     * 根据日记ID查询对应的事件列表
     * @param diaryId 日记ID
     * */
    List<DiaryEvent> selectByDiaryId(Long diaryId);

}
