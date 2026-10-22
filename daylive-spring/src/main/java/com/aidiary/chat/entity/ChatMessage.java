package com.aidiary.chat.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 聊天消息表
 * */
@Data
public class ChatMessage {
    private Long id;
    private String msgId;
    private Long sessionId;
    private Long userId;
    private LocalDate belongDate;
    private String role;
    private String content;
    private String messageType;
    private String mediaUrl;
    private String mediaDuration;
    private String turnId;
    private Integer tokens;
    private String auditStatus;
    private String auditTraceId;
    private String aigcMarked;
    private String excludeFromDiary;
    private Long deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
