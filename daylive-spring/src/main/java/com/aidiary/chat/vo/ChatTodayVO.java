package com.aidiary.chat.vo;

import lombok.Data;

import java.time.LocalDate;

@Data
public class ChatTodayVO {
    // 时间线ID
    private Long sessionId;
    // 归属日期
    private LocalDate belongDate;
    // 当天消息数量
    private Integer messageCount;
    // 创建时间
    private String createdAt;

    // 日记状态(0生成中/1成功/2失败/3需要重新生成)
    private Integer diaryStatus;
    // 摘要状态
    private Integer summaryStatus;

}
