package com.aidiary.chat.vo;

import lombok.Data;

import java.util.List;

@Data
public class SessionPageVO {
    private Long total;
    private List<ChatTodayVO> list;
}
