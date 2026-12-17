package com.example.clinic.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClientRequest(
        @NotBlank(message = "Укажите логин") @Size(min = 3, max = 50, message = "Логин от 3 до 50 символов") String login,
        @NotBlank(message = "Укажите пароль") @Size(min = 8, max = 100, message = "Пароль не короче 8 символов") String password,
        @NotBlank(message = "Укажите имя") String name,
        @NotBlank(message = "Укажите фамилию") String surname,
        @Size(max = 20, message = "Телефон не длиннее 20 символов") String phone,
        @Email(message = "Некорректная почта") String email) {}