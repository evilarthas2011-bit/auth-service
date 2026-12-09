package com.kuleshov.authservice.dto;

import jakarta.validation.constraints.NotBlank;

public record ValidateRequest(

        @NotBlank(message = "Token must not be blank")
        String token
) {
}