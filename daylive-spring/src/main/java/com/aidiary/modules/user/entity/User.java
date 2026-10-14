package com.aidiary.modules.user.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户表
 * user表
 * */
@Data
public class User {
    //主键
    private Long id;
    // 微信openid
    private String openid;
    // 微信unionid(可选)
    private String unionid;
    // 手机号密文
    private String phoneEncrypted;
    // 手机号哈希
    private String phoneHash;
    // 昵称
    private String nickname;
    // 头像
    private String avatarUrl;
    // 性别 0未知 1男 2女
    private Integer gender;
    // 时区
    private String timezone;
    // 每日对话配额
    private Integer adDailyQuota;
    // 是否开启提醒 0否 1是
    private Integer remindEnabled;
    // 提醒时间 HH:mm
    private String remindTime;
    // 最后登录实践
    private LocalDateTime lastLoginTime;
    // 用户状态 0禁用 1正常
    private Integer status;
    // 创建时间
    private LocalDateTime createTime;
    // 更新时间
    private LocalDateTime updateTime;
    // 软删除 0未删除 >0 为删除时间戳(秒)
    private Long deleted;
}
