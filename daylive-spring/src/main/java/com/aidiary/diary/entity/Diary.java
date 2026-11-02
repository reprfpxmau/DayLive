package com.aidiary.diary.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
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
    private Integer generateType;
    private Integer status;
    private LocalDateTime generatedAt;
    private Integer version;
    private Boolean isPublic;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;



}
