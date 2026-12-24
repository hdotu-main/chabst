package com.dongd.common.util;

import cn.hutool.core.util.StrUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Map;
import java.util.UUID;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expire}")
    private String expire;

    public String generateToken(Map<String, Object> claims) {
        return Jwts.builder()
                .addClaims(claims)
                .setId(UUID.randomUUID().toString())
                .setExpiration(new Date(System.currentTimeMillis() + getExpireMillis()))
                .signWith(SignatureAlgorithm.HS512, secret)
                .compact();
    }

    /**
     * Token 有效期（毫秒）
     */
    public long getExpireMillis() {
        try {
            return Long.parseLong(expire);
        } catch (Exception e) {
            return 86400000L;
        }
    }

    /**
     * 获取 Token 唯一标识（jti），用于单点登录会话校验
     */
    public String getTokenId(String token) {
        if (StrUtil.isBlank(token)) {
            return null;
        }
        try {
            return parseToken(token).getId();
        } catch (Exception e) {
            return null;
        }
    }

    public Claims parseToken(String token) {
        return Jwts.parser().setSigningKey(secret).parseClaimsJws(token).getBody();
    }

    public Long getUserId(String token) {
        if (StrUtil.isBlank(token)) {
            return null;
        }

        Claims claims;
        try {
            claims = parseToken(token);
        } catch (Exception e) {
            return null;
        }

        Object userId = claims.get("userId");
        if (userId == null) {
            return null;
        }
        return ((Number) userId).longValue();
    }

    public String getUserType(String token) {
        if (StrUtil.isBlank(token)) {
            return null;
        }

        Claims claims;
        try {
            claims = parseToken(token);
        } catch (Exception e) {
            return null;
        }

        return (String) claims.get("userType");
    }

    /**
     * 检查Token是否过期
     * @param token JWT Token
     * @return true-已过期或无效, false-有效
     */
    public boolean isExpired(String token) {
        if (StrUtil.isBlank(token)) {
            return true;
        }
        try {
            Claims claims = parseToken(token);
            return claims.getExpiration().before(new Date());
        } catch (Exception e) {
            return true;
        }
    }
}
