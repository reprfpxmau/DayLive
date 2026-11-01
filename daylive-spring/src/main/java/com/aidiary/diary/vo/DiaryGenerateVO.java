package com.aidiary.diary.vo;

import lombok.Data;

/**
 * 提交结果
 * 返回给前端的任务ID，用于轮询任务状态
 * */

@Data
public class DiaryGenerateVO {
    private Long taskId;
    private Long diaryId;
}
