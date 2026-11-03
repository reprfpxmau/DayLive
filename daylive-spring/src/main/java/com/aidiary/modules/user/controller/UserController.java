package com.aidiary.modules.user.controller;

import com.aidiary.common.result.Result;
import com.aidiary.common.vo.OkVO;
import com.aidiary.modules.user.dto.BindPhoneDTO;
import com.aidiary.modules.user.vo.OverviewVO;
import com.aidiary.modules.user.dto.RemindUpdateDTO;
import com.aidiary.modules.user.dto.UserUpdateDTO;
import com.aidiary.modules.user.service.UserService;
import com.aidiary.modules.user.vo.PhoneBindResultVO;
import com.aidiary.modules.user.vo.RemindVO;
import com.aidiary.modules.user.vo.UserInfoVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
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
    public Result<OkVO> update(@RequestBody UserUpdateDTO dto){
        userService.updateUserInfo(dto);
        return Result.ok(OkVO.of());
    }

    @PostMapping("/phone")
    public Result<PhoneBindResultVO> bindPhone(@Valid @RequestBody BindPhoneDTO dto){
        return Result.ok(userService.bindPhone(dto));
    }

    @GetMapping("/remind")
    public Result<RemindVO> getRemind(){
        return Result.ok(userService.getRemind());
    }
    @PutMapping("/remind")
    public Result<Void> updateRemind(@Valid @RequestBody RemindUpdateDTO dto){
        userService.updateRemind(dto);
        return Result.ok();
    }

    @GetMapping("/stats/overview")
    public Result<OverviewVO> getOverview(){
        return Result.ok(userService.getOverview());
    }
}
