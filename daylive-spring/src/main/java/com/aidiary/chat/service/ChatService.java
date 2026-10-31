package com.aidiary.chat.service;

import com.aidiary.chat.dto.request.ChatSendRequest;
import com.aidiary.chat.entity.ChatMessage;
import com.aidiary.chat.vo.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDate;
import java.util.List;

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

    /**
     * 发送消息到AI服务端
     * */
    void sendMessage(ChatSendRequest req, SseEmitter emitter);

    /**
     * 获取消息列表
     * @param pageNum
     * @param pageSize
     * @param belongDate
     * @return MessagePageVO
     * */
    MessagePageVO getMessages(int pageNum, int pageSize, LocalDate belongDate);

    /**
     * 根据消息ID获取消息
     * @param msgId
     * @return ChatMessageVO
     * */
    ChatMessageVO getMessage(String msgId);

    /**
     * 根据消息ID删除消息
     * @param msgId
     * */
    DeleteMessageVO deleteMessage(String msgId);

    /**
     * 不进日记
     * */
    DiaryMarkVO excludeFromDiary(String msgId);
    /**
     * 取消不进日记
     * */
    DiaryMarkVO includeInDiary(String msgId);
}
