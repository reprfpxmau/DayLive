package com.aidiary.diary.service;

import com.aidiary.diary.dto.DiaryGenerateDTO;
import com.aidiary.diary.dto.DiaryQueryDTO;
import com.aidiary.diary.vo.DiariesPageVO;
import com.aidiary.diary.vo.DiaryGenerateVO;
import com.aidiary.diary.vo.DiaryTaskStatusVO;
import com.aidiary.diary.vo.TodayDiaryStatusVO;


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
}
