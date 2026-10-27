package com.aidiary.chat.vo;

import lombok.Data;

import java.util.List;

@Data
public class MessagePageVO {
    private Long total;
    private List<ChatMessageVO> list;
}
