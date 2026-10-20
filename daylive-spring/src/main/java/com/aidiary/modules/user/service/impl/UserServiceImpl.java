package com.aidiary.modules.user.service.impl;

import com.aidiary.common.exception.BusinessException;
import com.aidiary.common.result.Result;
import com.aidiary.common.result.ResultCode;
import com.aidiary.framework.constant.UserContext;
import com.aidiary.modules.user.dto.UserUpdateDTO;
import com.aidiary.modules.user.entity.User;
import com.aidiary.modules.user.mapper.UserMapper;
import com.aidiary.modules.user.service.UserService;
import com.aidiary.modules.user.vo.UserInfoVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    /**
     * 获取当前用户信息
     * @return UserInfoVO
     */
    @Override
    public UserInfoVO getCurrentUser() {
        // 1.从ThreadLocal拿当前用户id
        Long userId = UserContext.getUserId();
        if (userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }

        // 2.查询用户信息
        User user = userMapper.selectById(userId);
        if (user == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED,"用户不存在或已注销");
        }
        return UserInfoVO.of(user);
    }

    /**
     * 更新用户信息
     * @Param UserUpdateDTO
     * */
    @Override
    public void updateUserInfo(UserUpdateDTO userUpdateDTO) {
        // 1.从ThreadLocal拿当前用户id
        Long userId = UserContext.getUserId();
        if (userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        // 2.查询用户信息是否存在
        User user = userMapper.selectById(userId);
        if ( user == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED,"用户不存在或已注销");
        }
        // 3.更新用户信息
            user.setId(userId);
            user.setNickname(userUpdateDTO.getNickname());
            user.setAvatarUrl(userUpdateDTO.getAvatarUrl());
            user.setGender(userUpdateDTO.getGender());
        // 4.更新数据库
            userMapper.updateById(user);

    }
}
