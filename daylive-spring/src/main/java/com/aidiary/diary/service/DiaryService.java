package com.aidiary.diary.service;

import com.aidiary.common.vo.OkVO;
import com.aidiary.diary.dto.DiaryGenerateDTO;
import com.aidiary.diary.dto.DiaryQueryDTO;
import com.aidiary.diary.dto.DiaryUpdateDTO;
import com.aidiary.diary.vo.*;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;


public interface DiaryService {

    /**
     * 获取日记分页列表
     * @param query 查询条件
     * @return 日记分页列表
     */
    DiariesPageVO getDiaries(DiaryQueryDTO query);

    /**
     * 获取生成日记任务
      * @param queryDate 查询条件
     * @return 生成日记任务
     */
    DiaryGenerateVO generateDiary(DiaryGenerateDTO queryDate);

    /**
     * 查询生成日记任务状态
     * @param taskId 任务ID
     * @return 生成日记任务状态
     */
    DiaryTaskStatusVO getGenerateStatus(Long taskId);

    /**
     * 查询今日日记状态
     * @return 今日日记状态
     */
    TodayDiaryStatusVO getTodayStatus();

    /**
     * 获取日记详情
      * @param diaryId 日记ID
     * @return 日记详情
     */
    DiaryDetailVO getDiaryDetail(Long diaryId);

    /**
     * 更新日记
     * */
    OkVO updateDiary(Long diaryId, DiaryUpdateDTO updateDTO);

    /**
     * 删除日记
     * @param diaryId 日记ID
     * @return 删除结果
     */
    OkVO deleteDiary(Long diaryId);

    /**
     * 获取日历数据
     * @param yearMonth 年月
     * @return 日历数据
     * */
    DiaryCalendarVO getCalendar(String yearMonth);

    /**
     * 获取统计信息
     *  */
    DiaryStatsVO getStats();
    /**
     * 重新生成日记
     * @param diaryId 日记ID
     * @return 生成结果
     */
    DiaryGenerateVO regenerate(Long diaryId);

    /**
     * 获取已删除的日记分页列表
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @return 已删除的日记分页列表
     */
    RecyclePageVO getDeletedDiaries(int pageNum, int pageSize);

    /**
     * 恢复日记
     * @param id 日记ID
     * @return 恢复结果
     */
    OkVO restoreDiary(Long id);

    /**
     * 永久删除日记
     * @param id 日记ID
     * @return 删除结果
     */
    OkVO permanentDiary(Long id);
}
