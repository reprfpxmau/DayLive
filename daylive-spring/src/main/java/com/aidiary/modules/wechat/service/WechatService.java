package com.aidiary.modules.wechat.service;

import com.aidiary.modules.wechat.dto.WxLoginResultDTO;

public interface WechatService {

    /**
     * 根据微信授权登录的code，获取session信息
     * @param code 授权登录的code
     * @return session信息
     */
    WxLoginResultDTO code2Session(String code);

    /**
     * 文本内容审核msgSecCheck
     */
    void checkText(String text);

    /**
     * 获取手机号
     */
    String getPhoneNumber(String code);
}
