package com.aidiary.diary.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 轮询结果
 * 用于返回任务状态信息让前端进行展示
 * */

@Data
public class DiaryTaskStatusVO {
    private Long taskId;
    // 任务状态 pending processing success failed
    private String status;
    // 进度 0 50 100
    private Integer progress;
    private String errorMessage;
    // 用来标识日记 id
    private Long diaryId;

    // 兜底字段
    private LocalDate belongDate;
}
