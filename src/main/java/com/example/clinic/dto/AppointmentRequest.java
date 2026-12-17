package com.example.clinic.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentRequest(
        @NotNull(message = "Выберите питомца") @JsonProperty("pet_id") Long petId,
        @NotNull(message = "Выберите врача") @JsonProperty("doctor_id") Long doctorId,
        @NotNull(message = "Выберите дату") LocalDate date,
        @NotNull(message = "Выберите время") LocalTime time) {}