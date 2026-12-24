package com.trustchain.auth;

import com.trustchain.common.BusinessException;
import com.trustchain.config.TrustChainProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final TrustChainProperties properties;

    public JwtService(TrustChainProperties properties) {
        this.properties = properties;
    }

    public String createAccessToken(AuthUser user) {
        Instant now = Instant.now();
        Instant expires = now.plusSeconds(properties.getJwt().getAccessTokenMinutes() * 60);
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("username", user.getUsername())
                .claim("role", user.getRole())
                .claim("orgId", user.getOrgId())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expires))
                .signWith(secretKey())
                .compact();
    }

    public Claims parse(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(secretKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception ex) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
    }

    private SecretKey secretKey() {
        String secret = properties.getJwt().getSecret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new BusinessException(500, "JWT 密钥未配置或长度不足 32 字节");
        }
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
