package com.aidiary.diary.vo;

import lombok.Data;

@Data
public class RecycleDiaryVO {
    private Long id;
    private String belongDate;   // diary_date
    private String title;
    private String content;      // 前 40 字预览
    private String mood;
    private String weather;
    private Integer status;
    private String deletedAt;    // 删除时间 yyyy-MM-dd HH:mm:ss
}