package com.aidiary.framework.security;

import com.aidiary.common.constant.RedisKeyConstants;
import com.aidiary.common.exception.BusinessException;
import com.aidiary.common.result.ResultCode;
import com.aidiary.framework.constant.UserContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;


/**
 * @Component`：通用，不属于 controller/service/repository 的工具类、通用组件用它
 * @Service/@Controller/@Repository`：语义化，方便阅读，底层能力和 @Component 一致
 * 登录态拦截器 拦截需要登录的请求
 * */
@Component
public class AuthInterceptor implements HandlerInterceptor {
    private static final String BEARER_PREFIX = "Bearer ";

    @Autowired
    private JwtTokenUtils jwtTokenUtils;

    @Autowired
    private RedisTemplate<String,String> redisTemplate;

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler){
        // 1.拿Authorization头
        String authHeader = request.getHeader("Authorization");
        // 2.判断Authorization头是否存在且以Bearer开头
        if(authHeader == null || !authHeader.startsWith(BEARER_PREFIX)){
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        String token = authHeader.substring(BEARER_PREFIX.length());
        // 3.验证是否过期
        Claims claims;
        try{
            // 3.1 解析jwt
            claims = jwtTokenUtils.parse(token);
        }catch (ExpiredJwtException e){
            // 3.2 此异常表示令牌已过期
            throw BusinessException.of(ResultCode.TOKEN_EXPIRED);
        }catch (RuntimeException e){
            // 3.3 其他运行时异常表示令牌无效
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        // 4.判断是否为accesstoken
        if (!jwtTokenUtils.TYPE_ACCESS.equals(jwtTokenUtils.getTokenType(claims))){
            throw BusinessException.of(ResultCode.UNAUTHORIZED,"令牌类型错误");
        }
            // 4.1从claims中获取用户ID
        Long userId = jwtTokenUtils.getUserId(claims);
        if(userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }

        // 5.查accesstoken是否在黑名单里
        String blackKey = RedisKeyConstants.formatKey(RedisKeyConstants.AUTH_TOKEN_BLACKLIST,token);
        if(Boolean.TRUE.equals(redisTemplate.hasKey(blackKey))){
            throw BusinessException.of(ResultCode.UNAUTHORIZED,"登录已失效，请重新登陆");
        }
        // 6.通过即将用户信息添加到请求头中
        UserContext.setUserId(userId);
        UserContext.setRawToken(token);
        return true;
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            Exception ex){
        // 清理ThreadLocal
        UserContext.clear();
    }

}
