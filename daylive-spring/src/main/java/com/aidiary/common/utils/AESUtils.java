package com.aidiary.common.utils;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 敏感字段加解密工具（手机号等数据库字段级加密），AES-256-GCM
 *
 * <p>密文格式：Base64( IV[12B] || ciphertext )，IV 每次加密随机生成。
 *
 * <p>密钥来源：32 字节密钥的 Base64 编码，由配置注入（生产环境放配置中心/KMS，
 * 禁止硬编码）。密钥轮换时需迁移存量数据。
 *
 * <p>另提供 SHA-256 摘要：手机号哈希查询（admin 后台按手机号哈希查用户）与
 * Token 黑名单 key 生成均基于此。
 */
public final class AESUtils {

    private AESUtils() {
    }

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    private static final SecureRandom RANDOM = new SecureRandom();

    /** 加密：plainText → Base64(IV + ciphertext)；key 为 32 字节密钥的 Base64 编码 */
    public static String encrypt(String plainText, String base64Key) {
        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            RANDOM.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, toSecretKey(base64Key), new GCMParameterSpec(GCM_TAG_LENGTH, iv));
            byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            byte[] result = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, result, 0, iv.length);
            System.arraycopy(cipherText, 0, result, iv.length, cipherText.length);
            return Base64.getEncoder().encodeToString(result);
        } catch (Exception e) {
            throw new IllegalStateException("AES 加密失败: " + e.getMessage(), e);
        }
    }

    /** 解密：Base64(IV + ciphertext) → 明文；密钥错误或密文被篡改将抛异常（GCM 校验失败） */
    public static String decrypt(String base64CipherText, String base64Key) {
        try {
            byte[] decoded = Base64.getDecoder().decode(base64CipherText);
            if (decoded.length < GCM_IV_LENGTH) {
                throw new IllegalArgumentException("密文长度不合法");
            }

            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] cipherText = new byte[decoded.length - GCM_IV_LENGTH];
            System.arraycopy(decoded, 0, iv, 0, GCM_IV_LENGTH);
            System.arraycopy(decoded, GCM_IV_LENGTH, cipherText, 0, cipherText.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, toSecretKey(base64Key), new GCMParameterSpec(GCM_TAG_LENGTH, iv));
            byte[] plainText = cipher.doFinal(cipherText);
            return new String(plainText, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("AES 解密失败: " + e.getMessage(), e);
        }
    }

    /** SHA-256 摘要（小写 hex）：手机号哈希查询、Token 黑名单 key */
    public static String sha256Hex(String data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 计算失败: " + e.getMessage(), e);
        }
    }

    /** 生成新的随机 256 位密钥并返回 Base64 编码（仅用于初始化配置） */
    public static String generateKey() {
        byte[] key = new byte[32];
        RANDOM.nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    private static SecretKeySpec toSecretKey(String base64Key) {
        byte[] keyBytes = Base64.getDecoder().decode(base64Key);
        if (keyBytes.length != 32) {
            throw new IllegalArgumentException("AES 密钥必须为 32 字节（Base64 编码的 256 位密钥）");
        }
        return new SecretKeySpec(keyBytes, ALGORITHM);
    }
}
