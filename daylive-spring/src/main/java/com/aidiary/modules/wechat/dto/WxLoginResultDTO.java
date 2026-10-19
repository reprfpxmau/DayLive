package com.aidiary.modules.wechat.dto;

import lombok.Data;

import java.security.PrivateKey;

@Data
public class WxLoginResultDTO {
    // 微信用户openid
    private String openid;
    // 微信用户unionid
    private String unionid;
    // 状态码
    private Integer errcode;
    // 状态码对应的消息
    private String errmsg;
}
