package com.aidiary.diary.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 事件抽取请求（Java → Python /internal/ai/chat/complete）
 * 内部接口统一 snake_case
 * */
@Data
public class EventAiRequest {

    @JsonProperty("task_type")
    private String taskType = "event_extract";

    @JsonProperty("user_id")
    private Long userId;

    @JsonProperty("belong_date")
    private String belongDate;

    private List<Message> messages = new ArrayList<>();

    @JsonProperty("existing_events")
    private List<ExistingEvent> existingEvents = new ArrayList<>();

    @Data
    public static class Message {
        @JsonProperty("turn_id")
        private String turnId;
        private String role;
        private String content;
    }

    @Data
    public static class ExistingEvent {
        @JsonProperty("event_type")
        private String eventType;
        @JsonProperty("event_name")
        private String eventName;
        @JsonProperty("event_time")
        private String eventTime;
    }
}