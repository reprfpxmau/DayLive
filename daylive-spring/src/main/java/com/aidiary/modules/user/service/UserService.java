package com.aidiary.modules.user.service;

import com.aidiary.modules.user.dto.BindPhoneDTO;
import com.aidiary.modules.user.dto.UserUpdateDTO;
import com.aidiary.modules.user.vo.PhoneBindResultVO;
import com.aidiary.modules.user.vo.UserInfoVO;

public interface UserService {

    /**
     * 获取当前用户信息
     * */
    UserInfoVO getCurrentUser();

    /**
     * 更新用户信息
     * */
    void updateUserInfo(UserUpdateDTO userUpdateDTO);

    /**
     * 绑定手机号
     * */
    PhoneBindResultVO bindPhone(BindPhoneDTO dto);


}
