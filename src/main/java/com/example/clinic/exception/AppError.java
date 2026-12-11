package com.example.clinic.exception;

import java.time.LocalDateTime;

public record AppError(int status, String message, LocalDateTime timestamp) {
    public AppError(int status, String message) {
        this(status, message, LocalDateTime.now());
    }
}