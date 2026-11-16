package com.aidiary.diary.vo;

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
public class DiaryEventVO {
    private Long eventId;
    private String eventType;
    private String eventName;
    private String eventTime;
    private String location;
    private String emotion;
    private String summary;
    /** auto=AI 抽取（只读） / manual=用户编辑（可改） */
    private String source;
}
