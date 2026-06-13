package com.tainted.counseling.web.dto;

import jakarta.validation.constraints.NotBlank;

public record SendMessageRequest(
        @NotBlank String personaKey,
        @NotBlank String userId,
        @NotBlank String message) {}
