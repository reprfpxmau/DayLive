package com.aidiary.diary.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * 对应Python中DiaryGenerateRequest的请求体
 * 包含用户输入的日记内容和生成日记的参数
 * */
@Data
public class DiaryAiRequest {

    @JsonProperty("user_id")
    private Long userId; // 用户ID

    @JsonProperty("diary_date")
    private String diaryDate;

    private List<Message> messages;

    @Data
    public static class Message {
        private String role;
        private String content;
    }
}
