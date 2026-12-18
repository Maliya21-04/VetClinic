package com.example.clinic.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record WorkDaysRequest(
        @NotNull @JsonProperty("doctor_id") Long doctorId,
        @NotNull @JsonProperty("date_from") LocalDate dateFrom,
        @NotNull @JsonProperty("date_to") LocalDate dateTo,
        @NotEmpty List<Integer> weekdays,
        @JsonProperty("start_time") LocalTime startTime,
        @JsonProperty("end_time") LocalTime endTime) {}