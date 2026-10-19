package com.aidiary.modules.auth.vo;

import com.aidiary.modules.user.vo.UserInfoVO;
import lombok.Data;

// 令牌信息+用户信息
@Data
public class TokenVO {
    // 访问令牌
    private String token;
    // 刷新令牌
    private String refreshToken;
    // 令牌有效期
    private Integer expiresIn;
    // 用户信息
    private UserInfoVO user;
}
