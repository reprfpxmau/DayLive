package com.aidiary.chat.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;


/**
 * 发送消息请求
 * */
@Data
public class ChatSendRequest {

    // 客户端生成的消息id
    @NotBlank(message = "msgId不能为空")
    private String msgId;

    // 轮次id
    @NotBlank(message = "turnId不能为空")
    private String turnId;

    //文本内容
    private String content;

    // text / image / audio
    @NotBlank(message = "messageType不能为空")
    private String messageType;

    // 媒体文件
    private String mediaUrl;
}
