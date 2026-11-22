package com.aidiary.diary.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DiaryEvent {



    private Long id;
    private Long diaryId;
    private Long userId;
    private String sourceTurnId;
    /** 完整来源轮次列表（JSON 数组文本） */
    private String sourceTurnIds;
    private String eventType;
    private String eventName;
    private LocalDateTime eventTime;
    private LocalDate eventDate;
    private String eventLocation;
    /** 涉及人物（JSON 数组文本，如 ["张三","李四"]） */
    private String peopleInvolved;
    private String emotion;
    private String summary;
    private LocalDateTime createdAt;
    private Long deleted;
}