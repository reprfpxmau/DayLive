package com.aidiary.framework.constant;

import com.aidiary.common.exception.BusinessException;
import com.aidiary.common.result.ResultCode;

/**
 * 当前登录用户上下文(ThreadLocal)
 * 作用:请求进来时，将userId和accessToken放入ThreadLocal中
 * 令Controller/Service/Dao层能通过静态方法获取当前登录用户信息而不需要方法接受Header参数
 *
 * */

public class UserContext {
    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> RAW_TOKEN = new ThreadLocal<>();

    // 开始时调用

    public static void setUserId(Long userId) {
        USER_ID.set(userId);
    }
    public static Long getUserId(){
        return USER_ID.get();
    }
    public static void setRawToken(String rawToken) {
        RAW_TOKEN.set(rawToken);
    }
    public static String getRawToken(){
        return RAW_TOKEN.get();
    }


    // 取当前登录用户ID，如果未登录则抛出异常
    public static Long requireUserId(){
        Long userId = USER_ID.get();
        if (userId == null) {
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        return userId;
    }


    // 结束后调用
    public static void clear () {
        USER_ID.remove();
        RAW_TOKEN.remove();
    }
}
