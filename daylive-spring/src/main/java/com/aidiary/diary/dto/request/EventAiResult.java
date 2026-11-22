package com.aidiary.diary.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 事件抽取结果（Python → Java）
 * Python 不返回数据库 ID
 * */
@Data
public class EventAiResult {

    private List<EventItem> events = new ArrayList<>();

    @Data
    public static class EventItem {
        @JsonProperty("event_type")
        private String eventType;
        @JsonProperty("event_name")
        private String eventName;
        @JsonProperty("event_time")
        private String eventTime;      // HH:mm
        private String location;
        private String emotion;
        private String summary;
        @JsonProperty("people_involved")
        private List<String> peopleInvolved = new ArrayList<>();
        @JsonProperty("source_turn_ids")
        private List<String> sourceTurnIds = new ArrayList<>();
        private Double confidence;
    }
}