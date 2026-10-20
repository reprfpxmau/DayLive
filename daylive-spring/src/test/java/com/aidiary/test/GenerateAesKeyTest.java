package com.aidiary.test;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * 当前工具类用于生成AES密钥
 * 放在Test是因为Test可以不通过启动项目而直接生成密钥
 * */
@Slf4j
@Service
public class GenerateAesKeyTest {
    public static void main(String[] args) {
        byte[] raw32ByteKey = new byte[32];
        new SecureRandom().nextBytes(raw32ByteKey);
        String base64Key = Base64.getEncoder().encodeToString(raw32ByteKey);
        System.out.println("生成好，直接复制：" + base64Key);
    }
}
