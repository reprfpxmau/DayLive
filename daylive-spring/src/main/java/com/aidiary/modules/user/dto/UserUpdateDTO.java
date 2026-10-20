package com.aidiary.modules.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UserUpdateDTO {

    private String nickname;
    private String avatarUrl;
    private int gender;
}
