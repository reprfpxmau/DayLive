package com.aidiary.modules.wechat.service.impl;

import com.aidiary.common.constant.RedisKeyConstants;
import com.aidiary.common.exception.BusinessException;
import com.aidiary.common.result.Result;
import com.aidiary.common.result.ResultCode;
import com.aidiary.common.utils.JsonUtils;
import com.aidiary.config.WechatConfig;
import com.aidiary.modules.wechat.dto.WxTokenResultDTO;
import com.aidiary.modules.wechat.service.WxAccessTokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class WxAccessTokenServiceImpl implements WxAccessTokenService {

    private static final String PATH_TOKEN = "/cgi-bin/token";

    @Autowired
    private WebClient wechatWebClient;
    @Autowired
    private WechatConfig wechatConfig;
    @Autowired
    private RedisTemplate<String,String> redisTemplate;

    /**
     * 获取微信访问令牌
     * */
    @Override
    public String getAccessToken(){
        // 1.先查缓存是否有微信AccessToken
        String cached = redisTemplate.opsForValue().get(RedisKeyConstants.WECHAT_ACCESS_TOKEN);
        if(cached != null && !cached.isEmpty()){
            return cached;
        }
        // 2.缓存未命中则向微信获取
                // TODO 分布式锁防止击穿
        String body = wechatWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(PATH_TOKEN)
                    .queryParam("grant_type", "client_credential")
                    .queryParam("appid",wechatConfig.getAppId())
                    .queryParam("secret",wechatConfig.getSecret())
                    .build())
                .retrieve()
                .bodyToMono(String.class)
                .block();
        // 3.解析access_token
        WxTokenResultDTO result = JsonUtils.parse(body,WxTokenResultDTO.class);
        if(result == null || result.getAccessToken() == null){
            log.warn("微信获取access_token失败，errcode：{},errmsg：{}",
                    result == null ? null : result.getErrcode(),
                    result == null ? null : result.getErrmsg());
            throw BusinessException.of(ResultCode.WECHAT_API_ERROR,"微信服务异常");
        }

        // 4.将微信accessToken写入Redis缓存中
        redisTemplate.opsForValue().set(
                RedisKeyConstants.WECHAT_ACCESS_TOKEN, // Redis key
                result.getAccessToken(), //redis value
                result.getExpiresIn() - 300, TimeUnit.SECONDS
        );
    return result.getAccessToken();
    }


}
