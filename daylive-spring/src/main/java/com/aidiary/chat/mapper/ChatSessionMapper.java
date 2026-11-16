package com.aidiary.chat.mapper;

import com.aidiary.chat.dto.ChatSessionDTO;
import com.aidiary.chat.vo.ChatTodayVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ChatSessionMapper {
    /**
     * 今日时间线
     */
    ChatTodayVO selectTodayVO(@Param("userId") Long userId, @Param("belongDate") LocalDate belongDate);

    /**
     * 插入今日时间线
     */
    int insert(ChatSessionDTO dto);

    /**
     * 获取历史会话
     * */
    List<ChatTodayVO> selectHistory(
            @Param("userId") Long userId,
            @Param("belongDate") LocalDate belongDate);

    /** 流结束后累加消息数、刷新最后消息时间 */
    int updateStats(@Param("sessionId") Long sessionId,
                    @Param("delta") int delta,
                    @Param("lastMessageAt") LocalDateTime lastMessageAt);


    void decreaseMessageCount(@Param("sessionId") Long sessionId,
                              @Param("delta") int delta);

    /** 按用户 + 日期 更新会话状态 */
    int updateStatusByDate(@Param("userId") Long userId,
                           @Param("belongDate") LocalDate belongDate,
                           @Param("status") Integer status);

    /** 首条消息写入时间线标题（仅在标题为空时生效） */
    int updateTitleIfEmpty(@Param("sessionId") Long sessionId,
                           @Param("title") String title);
}
