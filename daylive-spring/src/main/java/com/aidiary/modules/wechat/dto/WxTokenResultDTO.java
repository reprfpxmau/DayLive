package com.aidiary.modules.wechat.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class WxTokenResultDTO {
    // 微信访问令牌
    @JsonProperty("access_token")
    private String accessToken;
    // 令牌有效期，单位为秒
    @JsonProperty("expires_in")
    private Integer expiresIn;
    // 错误码
    private Integer errcode;
    // 错误信息
    private String errmsg;
}
