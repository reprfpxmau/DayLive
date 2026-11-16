package com.aidiary.chat.vo;

import lombok.Data;

import java.time.LocalDate;

@Data
public class ChatTodayVO {
    // 时间线ID
    private Long sessionId;
    // 归属日期
    private LocalDate belongDate;
    // 时间线标题（首条消息摘要）
    private String title;
    // 当天消息数量
    private Integer messageCount;
    // 创建时间
    private String createdAt;

    // 日记状态(0生成中/1成功/2失败/3需要重新生成)
    private Integer diaryStatus;
    // 当天日记ID（无日记时为空）
    private Long diaryId;
    // 当天心情（历史时间线返回）
    private String mood;

}
