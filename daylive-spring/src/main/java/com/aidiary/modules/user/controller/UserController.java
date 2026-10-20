package com.aidiary.modules.user.controller;

import com.aidiary.common.result.Result;
import com.aidiary.modules.user.dto.UserUpdateDTO;
import com.aidiary.modules.user.service.UserService;
import com.aidiary.modules.user.vo.UserInfoVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

/**
 * 用户
 * */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    // 获取当前用户信息
    @GetMapping("/info")
    public Result<UserInfoVO> getCurrent(){
        return Result.ok(userService.getCurrentUser());
    }

    @PutMapping("/info")
    public Result<Void> update(@RequestBody UserUpdateDTO dto){
        userService.updateUserInfo(dto);
        return Result.ok();
    }
}
