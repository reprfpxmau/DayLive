package com.aidiary.modules.user.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;


@Data
public class RemindUpdateDTO {
    @NotNull(message = "是否开启提醒不能为空")
    private Boolean enabled;
    @Pattern(regexp = "([01]?[0-9]|2[0-3]):[0-5][0-9]", message = "提醒时间格式错误")
    private String remindTime;
}
