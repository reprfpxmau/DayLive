package com.aidiary.diary.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 对应 Python 中 DiaryGenerateRequest 的请求体
 * 内部接口统一 snake_case
 * */
@Data
public class DiaryAiRequest {

    @JsonProperty("diary_id")
    private Long diaryId; // 日记 ID（Java 预建行）

    @JsonProperty("belong_date")
    private String belongDate; // 归属日期 YYYY-MM-DD

    private List<Message> messages = new ArrayList<>();

    @JsonProperty("valid_memory_ids")
    private List<Long> validMemoryIds = new ArrayList<>();

    @JsonProperty("exclude_turn_ids")
    private List<String> excludeTurnIds = new ArrayList<>();

    @Data
    public static class Message {
        @JsonProperty("turn_id")
        private String turnId;
        private String role;
        private String content;
        @JsonProperty("created_at")
        private String createdAt;   // yyyy-MM-dd HH:mm
    }
}
