package com.aidiary.modules.user.service;

import com.aidiary.modules.user.dto.UserUpdateDTO;
import com.aidiary.modules.user.vo.UserInfoVO;

public interface UserService {

    /**
     * 获取当前用户信息
     * */
    UserInfoVO getCurrentUser();

    /**
     *
     * */
    void updateUserInfo(UserUpdateDTO userUpdateDTO);
}
