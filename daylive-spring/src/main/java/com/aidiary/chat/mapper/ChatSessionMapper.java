package com.aidiary.chat.mapper;

import com.aidiary.chat.dto.ChatSessionDTO;
import com.aidiary.chat.vo.ChatTodayVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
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
}
