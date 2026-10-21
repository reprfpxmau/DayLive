package com.aidiary.modules.user.vo;

import lombok.Builder;
import lombok.Data;

@Builder
@Data
public class RemindVO {
    private Boolean enabled;
    private String remindTime;
}
