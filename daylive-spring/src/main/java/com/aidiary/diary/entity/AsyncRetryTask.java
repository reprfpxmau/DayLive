package com.aidiary.diary.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AsyncRetryTask {
    private Long id;
    private String taskType;
    private String bizId;
    private String payload;
    private Integer status;
    private Integer retryCount;
    private Integer maxRetry;
    private LocalDateTime nextRetryAt;
    private String lockedBy;
    private LocalDateTime lockUntil;
    private Integer version;
    private String errorMsg;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}