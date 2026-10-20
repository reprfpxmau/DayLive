package com.aidiary.modules.wechat.service;

public interface WxAccessTokenService {
    /**
     * 获取微信访问令牌
     * @return 访问令牌
     */
    String getAccessToken();
}
