package com.aidiary.diary.dto;

import lombok.Data;

import java.util.List;

@Data
public class DiaryUpdateDTO {

    private String title;
    private String content;
    private String mood;
    private String weather;

    private List<DiaryEventDTO> events;
}
