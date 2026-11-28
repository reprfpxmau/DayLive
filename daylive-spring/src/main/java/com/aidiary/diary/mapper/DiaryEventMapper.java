package com.aidiary.diary.mapper;

import com.aidiary.diary.entity.DiaryEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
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

    /**
     * 根据去重key查找事件
     *
     */
    DiaryEvent selectByDedupeKey(@Param("userId") Long userId,
                                 @Param("eventDate") LocalDate eventDate,
                                 @Param("eventType") String eventType,
                                 @Param("eventName") String eventName,
                                 @Param("eventTime") LocalDateTime eventTime);
    /**
     * 根据ID更新事件
     * */
    int updateFromAi(@Param("id") Long id,
                     @Param("diaryId") Long diaryId,
                     @Param("location") String location,
                     @Param("emotion") String emotion,
                     @Param("summary") String summary,
                     @Param("turnsJson") String turnsJson,
                     @Param("peopleInvolved") String peopleInvolved);
    int insertOne(@Param("diaryEvent") DiaryEvent diaryEvent);

    /**
     * 根据turnId判断事件是否存在
     * */
    int existsByTurnId(@Param("userId") Long userId,
                       @Param("turnId") String turnId);
    /**
     *  根据用户和日期查询事件列表
     * */
    List<DiaryEvent> selectByUserDate(@Param("userId") Long userId,
                                      @Param("eventDate") LocalDate eventDate);


    /**
     * 清空预抽取
     * */
    int deleteAutoEventsByUserDate(@Param("userId") Long userId,
                                   @Param("eventDate") LocalDate eventDate,
                                   @Param("deletedSource") Integer deletedSource);

    /**
     * 根据日记ID恢复日记
     * */
    void restoreDiaryById(@Param("diaryId") Long diaryId);

    /**
     * 根据ID物理删除事件
     * */
    void deletePhysicallyByDiaryId(@Param("diaryId") Long diaryId);

    /**
     * 定时任务根据日记ID列表删除事件
     * */
    void deleteEventsByDiaryIds(@Param("ids") List<Long> ids);
}
