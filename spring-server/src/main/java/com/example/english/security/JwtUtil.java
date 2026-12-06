package com.example.english.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    public static final String ROLE_USER = "user";
    public static final String ROLE_ADMIN = "admin";

    private final SecretKey key;
    private final long expireMillis;

    public JwtUtil(@Value("${app.jwt.secret}") String secret,
                   @Value("${app.jwt.expire-hours:72}") long expireHours) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMillis = expireHours * 3600_000L;
    }

    public String issue(Long userId) {
        return issue(userId, ROLE_USER);
    }

    /** 同签名密钥，靠 role 声明区分身份；两套拦截器各自校验，互不通用。 */
    public String issue(Long id, String role) {
        Date now = new Date();
        return Jwts.builder()
                .setSubject(String.valueOf(id))
                .claim("role", role)
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + expireMillis))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 解析普通用户 token。
     * 兼容：历史 token 没有 role 声明，按 user 处理，避免升级后所有人被踢下线。
     */
    public Long parse(String token) {
        Claims claims = claims(token);
        if (claims == null) {
            return null;
        }
        String role = claims.get("role", String.class);
        if (role != null && !ROLE_USER.equals(role)) {
            return null;
        }
        try {
            return Long.valueOf(claims.getSubject());
        } catch (Exception e) {
            return null;
        }
    }

    /** 解析管理员 token，role 必须是 admin。 */
    public Long parseAdmin(String token) {
        Claims claims = claims(token);
        if (claims == null || !ROLE_ADMIN.equals(claims.get("role", String.class))) {
            return null;
        }
        try {
            return Long.valueOf(claims.getSubject());
        } catch (Exception e) {
            return null;
        }
    }

    private Claims claims(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (Exception e) {
            return null;
        }
    }
}
