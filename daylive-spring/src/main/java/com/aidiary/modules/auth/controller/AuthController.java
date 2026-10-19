package com.aidiary.modules.auth.controller;

import com.aidiary.common.result.Result;
import com.aidiary.modules.auth.dto.LoginByCodeDTO;
import com.aidiary.modules.auth.dto.RefreshTokenDTO;
import com.aidiary.modules.auth.service.AuthService;
import com.aidiary.modules.auth.vo.TokenVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    @Autowired
    private AuthService authService;

    /**
     * 登录
     */
    @PostMapping("/login-by-code")
    public Result<TokenVO> loginByCode(@Valid @RequestBody LoginByCodeDTO dto) {
        return Result.ok(authService.loginByCode(dto));
    }

    @PostMapping("/refresh")
    public Result<TokenVO> refresh(@Valid @RequestBody RefreshTokenDTO dto){
        return Result.ok(authService.refresh(dto));
    }

}
