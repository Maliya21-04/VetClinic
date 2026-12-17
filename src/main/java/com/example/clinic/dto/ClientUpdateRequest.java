package com.example.clinic.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClientUpdateRequest(
        @NotBlank(message = "Укажите имя") String name,
        @NotBlank(message = "Укажите фамилию") String surname,
        @Size(max = 20, message = "Телефон не длиннее 20 символов") String phone,
        @Email(message = "Некорректная почта") String email) {}