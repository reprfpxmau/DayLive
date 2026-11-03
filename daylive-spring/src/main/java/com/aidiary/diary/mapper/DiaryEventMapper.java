package com.aidiary.diary.mapper;

import com.aidiary.diary.entity.DiaryEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DiaryEventMapper {


    /**
     * 根据日记ID查询对应的事件列表
     * @param diaryId 日记ID
     * */
    List<DiaryEvent> selectByDiaryId(Long diaryId);

    /**
     * 根据日记ID删除对应的事件列表
     * */
    int deleteEventsByDiaryId(@Param("diaryId") Long diaryId);

    /**
     * 批量插入事件列表
     * */
    int batchInsert(@Param("list") List<DiaryEvent> diaryEvents);

}
