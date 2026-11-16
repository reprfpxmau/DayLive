package com.aidiary.chat.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 聊天消息表
 * @Builder 只会生成Builder模式的getter方法 MyBatis靠setter方法赋值
 * @NoArgsConstructor 生成无参构造方法
 * @AllArgsConstructor 生成全参构造方法 MyBatis内部需要
 * */
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class ChatMessage {
    // id
    private Long id;
    // 消息id
    private String msgId;
    // 会话id
    private Long sessionId;
    // 用户id
    private Long userId;
    // 消息所属日期
    private LocalDate belongDate;
    // 角色
    private String role;
    // 内容
    private String content;
    // 消息类型
    private String messageType;
    // 媒体url
    private String mediaUrl;
    // 媒体时长
    private String mediaDuration;
    // 轮次id
    private String turnId;
    // 消耗token数
    private Integer tokens;
    // 生成状态 0生成中 1完成 2失败 3已取消（仅 assistant 有意义）
    private Integer generateStatus;
    // 审核状态
    private String auditStatus;
    // 审核跟踪id
    private String auditTraceId;
    // aigc标识是否添加
    private String aigcMarked;
    //不写入日记 0否 1是
    private String excludeFromDiary;
    // 用户主动删除 0未删 / >0 为删除时间戳
    private Long deleted;
    // 创建时间
    private LocalDateTime createdAt;
    // 更新时间
    private LocalDateTime updatedAt;
}
