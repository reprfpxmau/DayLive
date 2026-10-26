package com.aidiary.chat.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ChatStreamRequest {
    /** 会话轮次ID */
    @JsonProperty("turn_id")
    private String turnId;
    /** 用户ID */
    @JsonProperty("user_id")
    private Long userId;
    /** 用户输入内容 */
    private String content;
    /** 上下文消息 */
    private List<ChatMessage> messages = new ArrayList<>();

    @Data
    public static class ChatMessage {
        /** 角色 */
        private String role;
        /** 内容 */
        private String content;
    }
}
