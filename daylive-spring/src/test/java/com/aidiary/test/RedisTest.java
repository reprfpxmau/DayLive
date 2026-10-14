package com.aidiary.test;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Redis 连通性测试
 *
 * <p>运行前提：docker-compose-local.yml 已启动 Redis（localhost:6379）
 * 若 Redis 未启动，@SpringBootTest 启动阶段即失败
 */
@SpringBootTest
@DisplayName("Redis 连通性测试")
class RedisTest {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Test
    @DisplayName("set/get 读写一致")
    void testSetAndGet() {
        String key = "test";
        String value = "hello world";

        /** 带 60s 过期，避免测试数据长期残留
         * Duration.ofSeconds() 过期秒数
         */
        redisTemplate.opsForValue().set(key, value, Duration.ofSeconds(60));
        Object got = redisTemplate.opsForValue().get(key);

        // ① 肉眼核对：控制台输出
        System.out.println("=== RedisTest: get(\"" + key + "\") = " + got + " ===");

        // ② 断言：失败则测试标红，成功则标绿
        assertEquals(value, got);
    }
}
