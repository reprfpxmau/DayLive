package com.aidiary.diary.vo;

import lombok.Data;

@Data
public class DiaryVO {
    private Long id;
    private String belongDate;
    private String title;
    private String mood;
    private Integer wordCount;
    private Integer status;
    private Integer eventCount;
    private String createdAt;
}
