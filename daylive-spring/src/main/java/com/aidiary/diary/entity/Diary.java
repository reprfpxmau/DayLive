package com.aidiary.diary.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class Diary {
    private Long id;
    private Long userId;
    private LocalDate diaryDate;
    private String title;
    private String content;
    private Integer wordCount;
    private String mood;
    private String weather;
    private String rawTranscript;
    private String generateType;
    private String status;
    private LocalDateTime generatedAt;
    private Integer version;
    private Boolean isPublic;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;



}
