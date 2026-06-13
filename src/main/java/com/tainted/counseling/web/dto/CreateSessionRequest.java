package com.tainted.counseling.web.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateSessionRequest(
        @NotBlank String userId,
        @NotBlank String personaKey) {}
