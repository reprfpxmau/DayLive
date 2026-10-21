package com.aidiary.modules.user.service;

import com.aidiary.modules.user.dto.BindPhoneDTO;
import com.aidiary.modules.user.dto.OverviewVO;
import com.aidiary.modules.user.dto.RemindUpdateDTO;
import com.aidiary.modules.user.dto.UserUpdateDTO;
import com.aidiary.modules.user.vo.PhoneBindResultVO;
import com.aidiary.modules.user.vo.RemindVO;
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

    /**
     * 提醒设置
     * @return RemindVO
     * */
    RemindVO getRemind();

    /**
     * 更新提醒设置
     * @param dto
     * */
    void updateRemind(RemindUpdateDTO dto);

    /**
     * 获取统计概览
     * */
    OverviewVO getOverview();

}
