package com.aidiary.chat.mapper;

import com.aidiary.chat.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ChatMessageMapper {

    /**
     * 插入消息
     * 回填自增主键
     * */
    int insert(ChatMessage message);

    /**
     * 查询会话消息
     * 按 id 倒序取，调用方需要反转成时间正序
     * */
    List<ChatMessage> selectRecent(@Param("sessionId")Long sessionId,@Param("limit")int limit);
}
