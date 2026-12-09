package com.kuleshov.authservice.dto;

import com.kuleshov.authservice.entity.Role;

public record TokenResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        Long userId,
        Role role
) {
}