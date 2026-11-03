package com.aidiary.diary.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 对应日志事件
 * */
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class DiaryEventDTO {
    private String eventType;
    private String eventName;
    private String eventTime;
    private String location;
    private String emotion;
    private String summary;
}
