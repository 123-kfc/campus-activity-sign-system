package com.px.utils;

import com.px.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 令牌工具类。
 *
 * 令牌采用 HS256 对称签名，载荷里放 userId（subject）、username、role 三个声明，
 * 不放密码等敏感信息，因为 JWT 只做签名不做加密，任何人都能解出载荷内容。
 */
@Slf4j
@Component
public class JwtUtil {

    /** 自定义声明：登录账号 */
    public static final String CLAIM_USERNAME = "username";

    /** 自定义声明：角色值 */
    public static final String CLAIM_ROLE = "role";

    private final SecretKey secretKey;

    private final long expireMillis;

    /**
     * 构造工具类，密钥与有效期从配置读取。
     *
     * @param secret        签名密钥，HS256 要求不少于 32 字节
     * @param expireMinutes 令牌有效期（分钟）
     */
    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.expire-minutes:120}") long expireMinutes) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMillis = expireMinutes * 60 * 1000;
    }

    /**
     * 为登录成功的用户签发令牌。
     *
     * @param user 已通过身份校验的用户
     * @return 令牌字符串
     */
    public String generateToken(User user) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expireMillis);
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim(CLAIM_USERNAME, user.getUsername())
                .claim(CLAIM_ROLE, user.getRole())
                .issuedAt(now)
                .expiration(expiration)
                .signWith(secretKey)
                .compact();
    }

    /**
     * 校验签名与有效期并解析载荷。
     *
     * @param token 令牌字符串（不含 Bearer 前缀）
     * @return 载荷
     * @throws JwtException 签名不对、格式错误或已过期
     */
    public Claims parseToken(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
