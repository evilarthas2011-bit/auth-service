package com.kuleshov.authservice.security;

import com.kuleshov.authservice.config.JwtProperties;
import com.kuleshov.authservice.entity.Role;
import com.kuleshov.authservice.exception.InvalidTokenException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtTokenProvider {

    private final SecretKey key;
    private final long accessExpiration;
    private final long refreshExpiration;

    public JwtTokenProvider(JwtProperties properties) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.secret()));
        this.accessExpiration = properties.accessExpiration();
        this.refreshExpiration = properties.refreshExpiration();
    }

    public String generateAccessToken(Long userId, String login, Role role) {
        return buildToken(userId, login, role, TokenType.ACCESS, accessExpiration);
    }

    public String generateRefreshToken(Long userId, String login, Role role) {
        return buildToken(userId, login, role, TokenType.REFRESH, refreshExpiration);
    }

    private String buildToken(Long userId, String login, Role role, TokenType type, long expiration) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("login", login)
                .claim("role", role.name())
                .claim("type", type.name())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expiration))
                .signWith(key)
                .compact();
    }

    public Claims parseAccessToken(String token) {
        return parseOfType(token, TokenType.ACCESS);
    }

    public Claims parseRefreshToken(String token) {
        return parseOfType(token, TokenType.REFRESH);
    }

    private Claims parseOfType(String token, TokenType expected) {
        Claims claims = parse(token);
        String type = claims.get("type", String.class);
        if (!expected.name().equals(type)) {
            throw new InvalidTokenException("Expected " + expected + " token, got " + type);
        }
        return claims;
    }

    private Claims parse(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            throw new InvalidTokenException("Invalid or expired token");
        }
    }

    public Long getUserId(Claims claims) {
        return Long.valueOf(claims.getSubject());
    }

    public Role getRole(Claims claims) {
        return Role.valueOf(claims.get("role", String.class));
    }

    public long getAccessExpiration() {
        return accessExpiration;
    }
}