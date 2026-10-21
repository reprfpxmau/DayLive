package com.aidiary.modules.auth.service;

import com.aidiary.modules.auth.dto.LoginByCodeDTO;
import com.aidiary.modules.auth.dto.RefreshTokenDTO;
import com.aidiary.modules.auth.vo.TokenVO;

public interface AuthService {


    // 传入code，返回token信息以及用户信息
    TokenVO loginByCode(LoginByCodeDTO dto);

    // 传入refreshToken，返回token信息以及用户信息
    TokenVO refresh(RefreshTokenDTO dto);

    // 登出
    void logout(String accessToken);
}
