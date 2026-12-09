package com.kuleshov.authservice.security;

import com.kuleshov.authservice.config.JwtProperties;
import com.kuleshov.authservice.entity.Role;
import com.kuleshov.authservice.exception.InvalidTokenException;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JWT token provider")
class JwtTokenProviderTest {

    private JwtTokenProvider provider;

    @BeforeEach
    void setUp() {
        String secret = Base64.getEncoder().encodeToString(
                "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));
        provider = new JwtTokenProvider(new JwtProperties(secret, 900_000L, 604_800_000L));
    }

    @Test
    @DisplayName("access token should contain user id and role")
    void accessToken_shouldContainUserIdAndRole() {
        String token = provider.generateAccessToken(42L, "ivan", Role.USER);

        Claims claims = provider.parseAccessToken(token);

        assertThat(provider.getUserId(claims)).isEqualTo(42L);
        assertThat(provider.getRole(claims)).isEqualTo(Role.USER);
        assertThat(claims.get("login", String.class)).isEqualTo("ivan");
        assertThat(claims.get("type", String.class)).isEqualTo("ACCESS");
    }

    @Test
    @DisplayName("admin role should be preserved in token")
    void adminToken_shouldPreserveRole() {
        String token = provider.generateAccessToken(1L, "admin", Role.ADMIN);

        assertThat(provider.getRole(provider.parseAccessToken(token))).isEqualTo(Role.ADMIN);
    }

    @Test
    @DisplayName("refresh token must not be accepted as access token")
    void refreshToken_shouldNotPassAsAccess() {
        String refresh = provider.generateRefreshToken(42L, "ivan", Role.USER);

        assertThatThrownBy(() -> provider.parseAccessToken(refresh))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("Expected ACCESS");
    }

    @Test
    @DisplayName("tampered token should be rejected")
    void tamperedToken_shouldBeRejected() {
        String token = provider.generateAccessToken(42L, "ivan", Role.USER);
        String tampered = token.substring(0, token.length() - 5) + "AAAAA";

        assertThatThrownBy(() -> provider.parseAccessToken(tampered))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    @DisplayName("expired token should be rejected")
    void expiredToken_shouldBeRejected() {
        JwtProperties shortLived = new JwtProperties(
                Base64.getEncoder().encodeToString(
                        "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8)),
                -1_000L, -1_000L);
        JwtTokenProvider expiredProvider = new JwtTokenProvider(shortLived);

        String token = expiredProvider.generateAccessToken(42L, "ivan", Role.USER);

        assertThatThrownBy(() -> provider.parseAccessToken(token))
                .isInstanceOf(InvalidTokenException.class);
    }
}