package com.aidiary.diary.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class DiaryDetailVO {

    private Long id;
    private String belongDate;
    private String title;
    private String content;
    private String mood;
    private String weather;
    private Integer wordCount;
    private Integer status;
    private Integer aigcMarked;
    private List<DiaryEventVO> events;
    private String generatedAt;
    private String createdAt;
}