package com.aidiary.chat.service;

import com.aidiary.chat.vo.ChatTodayVO;

public interface ChatService {
    /**
     * 获取今日时间线对话窗口
     * @return ChatTodayVO
     */
    ChatTodayVO getToday () ;
}
