package com.aidiary.modules.auth.service.impl;

import com.aidiary.common.constant.RedisKeyConstants;
import com.aidiary.common.exception.BusinessException;
import com.aidiary.common.result.ResultCode;
import com.aidiary.framework.security.JwtTokenUtils;
import com.aidiary.modules.auth.dto.LoginByCodeDTO;
import com.aidiary.modules.auth.dto.RefreshTokenDTO;
import com.aidiary.modules.auth.service.AuthService;
import com.aidiary.modules.auth.vo.TokenVO;
import com.aidiary.modules.user.entity.User;
import com.aidiary.modules.user.mapper.UserMapper;
import com.aidiary.modules.user.vo.UserInfoVO;
import com.aidiary.modules.wechat.dto.WxLoginResultDTO;
import com.aidiary.modules.wechat.service.WechatService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * AuthServiceImpl类实现了AuthService接口，提供了用户认证相关的服务。
 * 该类使用@Slf4j注解来启用日志记录功能，并使用@Service注解将其标记为Spring的服务组件。
 */
@Slf4j
@Service
public class AuthServiceImpl implements AuthService {
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private WechatService wechatService;
    @Autowired
    private JwtTokenUtils jwtTokenUtils;
    @Autowired
    RedisTemplate<String, String> redisTemplate;

    /**
     * 根据微信登录授权码登录
     * */
    @Override
    public TokenVO loginByCode(LoginByCodeDTO dto) {
        // 1.用code获取openid
        WxLoginResultDTO wx = wechatService.code2Session(dto.getCode());
        String openid = wx.getOpenid();
        // 2.根据openid查询用户信息
        User user = userMapper.selectByOpenid(openid);
        // 3.如果用户不存在则创建新用户
        if (user == null){
            user = new User ();
            user.setOpenid(openid);
            user.setNickname("小暖用户" + (int)(Math.random() * 10000)); //生成4位随机数
            user.setAvatarUrl(null);
            user.setLastLoginAt(LocalDateTime.now());
            userMapper.insert(user);
        } else {
            userMapper.updateLastLoginAt(user.getId(), LocalDateTime.now()); // 更新用户最后登录时间
            log.info("用户ID：{}，昵称：{}，最后登录时间：{}", user.getId(), user.getNickname(), user.getLastLoginAt());
        }
        return issueAndStoreTokens(user);
    }

    /**
     * 刷新访问令牌
     * */
    @Override
    public TokenVO refresh(RefreshTokenDTO dto) {
        // 1.解析refresh_token是否有效
            // 1.1 Claims作用是
        Claims claims = jwtTokenUtils.parse(dto.getRefreshToken());
        // 2.校验refresh_token
        if(!jwtTokenUtils.TYPE_REFRESH.equals(jwtTokenUtils.getTokenType(claims))){
            throw new BusinessException(ResultCode.UNAUTHORIZED,"令牌类型不匹配");
        }
        // 通过claims获取用户ID
        Long userid = jwtTokenUtils.getUserId(claims);
        if(userid == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        // 2.验证Redis中是否存在该refresh_token
        String refreshKey = RedisKeyConstants.formatKey(
                RedisKeyConstants.AUTH_REFRESH_TOKEN, userid
        );
        Object stored = redisTemplate.opsForValue().get(refreshKey);
        if (stored == null || !stored.toString().equals(dto.getRefreshToken())){
            throw BusinessException.of(ResultCode.UNAUTHORIZED,"登录态已失效请重新登录");
        }
        // 3.校验用户仍存在且正常
        User user = userMapper.selectById(userid);
        // 返回新生成的access_token
        return issueAndStoreTokens(user);
    }



    /**
     * 登出
     * */
    public void logout(String accessToken) {
        // 0.剥去Bearer Bearer表示接下里的字符串是一个Token
        if(accessToken != null && accessToken.startsWith("Bearer "))
            // 0.1 剥去Bearer
            accessToken = accessToken.substring(7);
        // 1.将accesstoken加入黑名单
        if (accessToken == null || accessToken.isEmpty()){
            return;
        }
        Long userId = null;
        // 2.从claims中获取用户ID
        try {
            // 2.1 解析正常 拿到uid和过期时间
            Claims claims = jwtTokenUtils.parse(accessToken);
            if (!jwtTokenUtils.TYPE_ACCESS.equals(jwtTokenUtils.getTokenType(claims))) {
                return;
            }
            userId = jwtTokenUtils.getUserId(claims);
            // 3.拉黑accessToken TTL=全局时间 - 当前剩余时间
            long ttlSeconds = (claims.getExpiration().getTime() - System.currentTimeMillis()) / 1000;
            if (ttlSeconds > 0) {
                // 3.1 定义黑名单key并将key加入黑名单
                String blackKey = RedisKeyConstants.formatKey(
                        RedisKeyConstants.AUTH_TOKEN_BLACKLIST, accessToken);
                redisTemplate.opsForValue().set(blackKey, "1", ttlSeconds, TimeUnit.SECONDS);
            }
        }catch (ExpiredJwtException e){
            // 2.2 解析异常 拿不到uid 则从e.getClaims()中获取
            userId = jwtTokenUtils.getUserId(e.getClaims());
        }catch (JwtException e){
            // 2.3 解析异常 token无效
            return;
        }
        // 4.删除refresh_token
        if(userId != null){
            String refreshKey = RedisKeyConstants.formatKey(
                    RedisKeyConstants.AUTH_REFRESH_TOKEN,userId);
            redisTemplate.delete(refreshKey);
            log.info("用户ID：{}，已登出", userId);
        }
    }

    /**
     * 公共功能：生成并存储令牌并返回用户信息
     * */
    private TokenVO issueAndStoreTokens(User user){
        String accessToken = jwtTokenUtils.generateAccessToken(user.getId());
        String refreshToken = jwtTokenUtils.generateRefreshToken(user.getId());

        String refreshKey = RedisKeyConstants.formatKey(
                // 格式化key并加入白名单
                RedisKeyConstants.AUTH_REFRESH_TOKEN,user.getId());
        redisTemplate.opsForValue().set(
                        refreshKey, //key
                        refreshToken, //value
                        jwtTokenUtils.getRefreshExpireSeconds(), //读取配置内的过期时间
                        TimeUnit.SECONDS //时间单位
                );
        TokenVO vo = new TokenVO();
        vo.setToken(accessToken);
        vo.setRefreshToken(refreshToken);
        vo.setExpiresIn((int) jwtTokenUtils.getAccessExpireSeconds());
        vo.setUser(UserInfoVO.of(user));
        return vo;
    }

}
