package com.aidiary.diary.mapper;

import com.aidiary.diary.dto.DiaryQueryDTO;
import com.aidiary.diary.dto.DiaryUpdateDTO;
import com.aidiary.diary.entity.Diary;
import com.aidiary.diary.entity.DiaryEvent;
import com.aidiary.diary.vo.DiaryVO;
import com.aidiary.diary.vo.RecycleDiaryVO;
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

    // 插入日记
    int insert(Diary diary);

    // 更新已有日记的正文与相关字段
    int updateContent(Diary diary);

    // 根据ID查询日记
    Diary selectDetailById(@Param("id") Long id,
                           @Param("userId")Long userId);

    // 更新日记
    int updateDetail(@Param("userId") Long userId,
                         @Param("id") Long id,
                         @Param("dto") DiaryUpdateDTO dto,
                         @Param("wordCount") Integer wordCount);

    // 软删除日记
    int softDelete(@Param("userId") Long userId,
                   @Param("id") Long id);

    // 查询已有日记
    List<Diary> selectByMonth(@Param("userId") Long userId,
                              @Param("start") LocalDate start,
                              @Param("end") LocalDate end);

    // 查询用户日记总数
    Integer countAll(@Param("userId") Long userId);

    // 查询用户某月日记总数
    Integer countByMonth(@Param("userId") Long userId,
                         @Param("start") LocalDate start,
                         @Param("end") LocalDate end);

    // 查询用户某月日记总字数
    Integer sumWordsByMonth(@Param("userId") Long userId,
                             @Param("start") LocalDate start,
                             @Param("end") LocalDate end);

    // 查询用户全部日记日期
    List<LocalDate> selectAllDates(@Param("userId") Long userId);

    // 更新日记状态
    // 置为生成中：0/1/2/3 都允许 → 0
        int markGenerating(@Param("userId") Long userId,
                           @Param("diaryDate") LocalDate diaryDate);

        // 生成失败：只允许 0 → 2
        int markFailed(@Param("userId") Long userId,
                       @Param("diaryDate") LocalDate diaryDate);

    /** 预建"生成中"日记行：只写必填列，其余留空 */
    int insertGenerating(@Param("userId") Long userId,
                         @Param("diaryDate") LocalDate diaryDate);

    void markNeedRecalculateAfter(@Param("userId") Long userId,
                                  @Param("diaryDate") LocalDate diaryDate,
                                  @Param("turnId") String turnId);

    /** 查询回收站日记列表 */
    List<RecycleDiaryVO> selectRecyclePage(@Param("userId") Long userId);

    /** 查询回收站中的日记信息 */
    Diary selectDeletedById(@Param("id") Long id,
                            @Param("userId") Long userId);

    /** 恢复日记 */
    int restoreDiary(@Param("id") Long id,
                     @Param("userId") Long userId);


    /** 永久删除日记 */
    int permanentDiary(@Param("id") Long id,
                       @Param("userId") Long userId);

    /** 查询过期的删除的日记ID列表 */
    List<Long> selectExpiredDeletedIds(@Param("before") long before,
                                       @Param("limit") int limit);

    /** 定时任务根据ID列表永久删除日记 */
    void deleteDiariesByIds(@Param("ids") List<Long> ids);
}
