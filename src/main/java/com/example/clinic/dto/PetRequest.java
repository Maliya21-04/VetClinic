package com.example.clinic.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PetRequest(
        @NotBlank(message = "Укажите кличку") @Size(max = 50, message = "Кличка не длиннее 50 символов") String name,
        @NotBlank(message = "Укажите вид животного") @Size(max = 50, message = "Вид не длиннее 50 символов") String species,
        @Size(max = 50, message = "Порода не длиннее 50 символов") String breed,
        @JsonProperty("birth_date") LocalDate birthDate,
        @Pattern(regexp = "MALE|FEMALE", message = "Некорректный пол") String gender,
        @JsonProperty("owner_id") Long ownerId) {}