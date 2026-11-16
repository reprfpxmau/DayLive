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
     * @param deletedSource 删除来源 1删日记 2删消息 3重生成或编辑替换
     * */
    int deleteEventsByDiaryId(@Param("diaryId") Long diaryId,
                              @Param("deletedSource") Integer deletedSource);

    /**
     * 只软删用户手动事件（source_turn_id='manual'），AI 抽取事件保留
     * */
    int deleteManualEventsByDiaryId(@Param("diaryId") Long diaryId,
                                    @Param("deletedSource") Integer deletedSource);

    /**
     * 按来源轮次软删事件
     * @param deletedSource 删除来源 1删日记 2删消息 3重生成或编辑替换
     * */
    int softDeleteByTurnId(@Param("userId") Long userId,
                           @Param("turnId") String turnId,
                           @Param("deletedSource") Integer deletedSource);

    /**
     * 批量插入事件列表
     * */
    int batchInsert(@Param("list") List<DiaryEvent> diaryEvents);

}
