package com.aidiary.test;

import com.aidiary.modules.user.mapper.UserMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 用户登录相关功能测试
 *
 */
@SpringBootTest
@DisplayName("用户登录相关功能测试")
class UserTest {
    @Autowired
    private UserMapper userMapper;

    @Test
    @DisplayName("查询用户登录信息")
    void testUserLogin() {
        System.out.println("使用openid查询用户登录信息：" + userMapper.selectByOpenid("openid"));
        System.out.println("使用id查询用户登录信息：" + userMapper.selectById(1L));
    }

}
