package com.aidiary.modules.wechat.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 微信手机号结果DTO
 */
@Data
public class WxPhoneResultDTO {
    private Integer errcode;
    private String errmsg;

    @JsonProperty("phone_info")
    private PhoneInfo phoneInfo;

    @Data

    public static class PhoneInfo{
        @JsonProperty("purePhoneNumber")
        private String purePhoneNumber;
        @JsonProperty("countryCode")
        private String countryCode;
    }
}
