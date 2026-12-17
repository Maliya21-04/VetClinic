package com.example.clinic.dto;

import jakarta.validation.constraints.NotBlank;

public record StatusRequest(@NotBlank(message = "Укажите статус") String status) {}