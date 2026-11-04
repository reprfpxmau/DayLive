package com.aidiary.diary.vo;

import lombok.Data;

import java.util.List;

@Data
public class DiaryCalendarVO {
    private String year;
    private String month;
    private List<DiaryDayVO> days;

    @Data
    public static class DiaryDayVO {
        private String date;
        private boolean hasDiary;
        private String mood;
    }
}
