package com.aidiary.modules.wechat.service.impl;

import com.aidiary.common.exception.BusinessException;
import com.aidiary.common.result.ResultCode;
import com.aidiary.common.utils.JsonUtils;
import com.aidiary.config.WechatConfig;
import com.aidiary.modules.wechat.dto.WxLoginResultDTO;
import com.aidiary.modules.wechat.service.WechatService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * 微信服务实现类
 */
@Slf4j
@Service
public class WechatServiceImpl implements WechatService {

    private static final String PATH_CODE2SESSION = "/sns/jscode2session";

    @Autowired
    private WebClient wechatWebClient;
    @Autowired
    private WechatConfig wechatConfig;

    /**
     * 根据微信授权登录的code，获取session信息
     * @param code 授权登录的code
     * @return session信息
     */
    @Override
    public WxLoginResultDTO code2Session(String code){
        String body = wechatWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(PATH_CODE2SESSION)
                        .queryParam("appid", wechatConfig.getAppId())
                        .queryParam("secret", wechatConfig.getSecret())
                        .queryParam("js_code", code)
                        .queryParam("grant_type", "authorization_code")
                        .build())
                .retrieve()
                .bodyToMono(String.class)
                .block();
        // 解析返回的JSON字符串为WxLoginResultDTO对象
        WxLoginResultDTO result = JsonUtils.parse(body,WxLoginResultDTO.class);
        // 判断openid是否为空与JWT是否为空，如果为空则抛出异常
        if(result == null || result.getOpenid() == null){
            log.warn("微信code2Session失败，code：{},message：{}",
                    result == null ? null : result.getErrcode(),
                    result == null ? null : result.getErrmsg());
                throw BusinessException.of(ResultCode.WECHAT_API_ERROR,"微信登录失败，请稍后再试");
            }
            return result;
        }

    /**
     * 文本内容审核
     *
     */
    @Override
    public void checkText(String text) {
        // 用 access_token 调 msgSecCheck；access_token 从 Redis 集中缓存取（项目硬约束）
        // TODO: 接微信安全接口 /api/sns/msgSecCheck，返回 errcode != 0 时抛 CONTENT_FILTER 异常
        // 如何取 access_token：项目硬约束要求集中缓存到 Redis，多实例共享，需另写一个 WxAccessTokenService
    }
}

