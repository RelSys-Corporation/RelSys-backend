package com.infrastructure.security.exceptionTreatment.dtos;

import io.quarkus.runtime.annotations.RegisterForReflection;

import java.time.LocalDateTime;

@RegisterForReflection
public record ErrorResponseDto(
        String message,
        int status,
        LocalDateTime timestamp) {
    public ErrorResponseDto(String message, int status) {
        this(message, status, LocalDateTime.now());
    }
}
