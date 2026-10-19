package com.aidiary.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 用于微信登录的 DTO
 * */
@Data
public class LoginByCodeDTO {

    // @NotBlank注解用于确保字段不为空白，即字段不能为空、空字符串或仅包含空白字符。
    @NotBlank(message = "微信登录code不能为空")
    private String code;
}
