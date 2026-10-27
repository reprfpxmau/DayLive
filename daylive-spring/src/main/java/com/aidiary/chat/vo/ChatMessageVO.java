package com.aidiary.chat.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageVO {
    private Long id;
    private String turnId;
    private String role;
    private String messageType;
    private String content;
    private String mediaUrl;
    private String asrText;
    private Integer generateStatus;
    private Integer excludeFromDiary;
    private Integer aigcMarked;
    private String createdAt;

    // 存放前端生成的msgId
    private String msgId;
}
