package com.kuleshov.authservice.dto;

import com.kuleshov.authservice.entity.Role;

import java.time.LocalDateTime;

public record UserCredentialsResponse(
        Long id,
        String login,
        Role role,
        LocalDateTime createdAt
) {
}