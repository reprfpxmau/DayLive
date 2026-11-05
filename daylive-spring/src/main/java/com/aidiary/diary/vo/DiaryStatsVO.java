package com.aidiary.diary.vo;

import lombok.Data;

@Data
public class DiaryStatsVO {
    private Long totalCount;
    private Integer currentStreak;
    private Integer maxStreak;
    private Integer thisMonthCount;
    private Integer thisMonthWordCount;
}
