package com.aidiary.chat.service;

import com.aidiary.chat.vo.ChatTodayVO;
import com.aidiary.chat.vo.SessionPageVO;

public interface ChatService {
    /**
     * 获取今日时间线对话窗口
     * @return ChatTodayVO
     */
    ChatTodayVO getToday () ;

    /**
     * 获取历史时间线
     * @param pageNum
     * @param pageSize
     * @return List<ChatTodayVO>
     * */
    SessionPageVO getHistory (int pageNum, int pageSize) ;
}
