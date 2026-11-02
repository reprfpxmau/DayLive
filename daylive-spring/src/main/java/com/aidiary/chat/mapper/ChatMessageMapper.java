package com.aidiary.chat.mapper;

import com.aidiary.chat.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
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

    /**
     * 消息列表
     * */
    List<ChatMessage> selectPageByDate(@Param("userId")Long userId,
                                        @Param("belongDate")LocalDate belongDate);

    /**
     * 消息详细
     * */
    ChatMessage selectByMsgId(@Param("userId")Long userId,
                              @Param("msgId")String msgId);


    /**
     * 软删除
     * */
    int softDelete(@Param("userId")Long userId,
                    @Param("msgId")String msgId);

    /** 标记消息不进日记，返回影响行数 */
    int markExcludeFromDiary(@Param("userId") Long userId,
                             @Param("msgId") String msgId,
                             @Param("excludeFromDiary") Integer excludeFromDiary);

    /** 当天日记置为需重算（仅 status=1 时生效） */
    int markDiaryNeedRegenerate(@Param("userId") Long userId,
                                @Param("diaryDate") LocalDate diaryDate);

    int countForDiary(@Param("userId") Long userId,
                       @Param("belongDate") LocalDate belongDate);

    /** 查询当天参与日记的消息 用于生成日记 */
    List<ChatMessage> selectForDiary(@Param("userId") Long userId,
                                     @Param("belongDate") LocalDate belongDate);
}
