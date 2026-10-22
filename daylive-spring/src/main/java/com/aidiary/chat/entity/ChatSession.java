package com.aidiary.chat.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class ChatSession {
    private Long id;
    private Long userId;
    private LocalDate diaryDate;
    private String title;
    private LocalDateTime lastMessageAt;
    private Integer messageCount;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long deleted;
}