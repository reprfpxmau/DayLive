package com.aidiary.modules.user.dto;

import lombok.Data;

@Data
public class OverviewVO {

    // 日记总数
    private Long diaryCount;

    // 连续打卡天数
    private Integer currentStreak;

    // 历史总字数
    private Long totalWordCount;

    // 长期记忆条数
    private Integer memoryCount;

}
