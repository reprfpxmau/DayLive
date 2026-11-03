package com.aidiary.diary.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DiaryEvent {
    private Long id;
    private Long diaryId;
    private Long userId;
    private String sourceTurnId;
    private String eventType;
    private String eventName;
    private LocalDateTime eventTime;
    private LocalDate eventDate;
    private String eventLocation;
    private String emotion;
    private String summary;
    private LocalDateTime createdAt;
    private Long deleted;
}