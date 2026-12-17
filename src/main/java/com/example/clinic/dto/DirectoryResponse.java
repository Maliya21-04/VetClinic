package com.example.clinic.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record DirectoryResponse(
        Long id, String name, String surname, String login, String email, String phone,
        @JsonProperty("birth_date") LocalDate birthDate) {}