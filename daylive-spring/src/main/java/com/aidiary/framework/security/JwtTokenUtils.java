package com.aidiary.framework.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import io.jsonwebtoken.security.Keys;
import java.util.Date;

/**
 * 工具类，用于生成和解析JWT令牌
 * */
@Component
@Data
public class JwtTokenUtils {
    // JWT令牌的签名密钥
    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";

    private static final String CLAIM_UID = "uid";
    private static final String CLAIM_TYPE = "type";

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-expire}")
    private long accessExpireSeconds;

    @Value("${jwt.refresh-expire}")
    private long refreshExpireSeconds;

    // 由secret生成的密钥
    private SecretKey key;

    // @PostConstruct 作用:Bean初始化完成执行一次
    @PostConstruct
    void init(){
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    // 生成短期访问令牌
    public String generateAccessToken(Long userId) {

        return generate(userId,TYPE_ACCESS, accessExpireSeconds);
    }
    // 生成长效访问令牌
    public String generateRefreshToken(Long userId) {

        return generate(userId,TYPE_REFRESH, refreshExpireSeconds);
    }

    // 生成JWT令牌
    public String generate(Long userId,String type,long ttlSeconds){
        Date now = new Date();
        return Jwts.builder()
                .claim(CLAIM_UID, userId) // 用户ID
                .claim(CLAIM_TYPE, type) // 令牌类型
                .issuedAt(now) //签发时间
                .expiration(new Date(now.getTime() + ttlSeconds * 1000)) //过期时间
                .signWith(key) //签名密钥
                .compact(); //生成令牌
    }

    //解析令牌
    public Claims parse(String token){
        return Jwts.parser()
                .verifyWith(key) // 验证密钥
                .build()
                .parseSignedClaims(token) // 解析令牌
                .getPayload(); // 获取载荷
    }

    // 从令牌中获取用户ID
    public Long getUserId(Claims claims){
        Object uid = claims.get(CLAIM_UID);
        return uid ==null ? null : Long.valueOf(uid.toString());
    }

    // 从令牌中获取令牌类型
    public String getTokenType(Claims claims){
        return claims.get(CLAIM_TYPE, String.class);
    }

}
