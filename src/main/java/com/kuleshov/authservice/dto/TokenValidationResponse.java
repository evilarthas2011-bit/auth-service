package com.kuleshov.authservice.dto;

import com.kuleshov.authservice.entity.Role;

import java.time.Instant;

public record TokenValidationResponse(
        boolean valid,
        Long userId,
        String login,
        Role role,
        Instant expiresAt
) {
}