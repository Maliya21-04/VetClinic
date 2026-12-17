package com.example.clinic.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record RecordResponse(
        Long id,
        @JsonProperty("visit_date") LocalDate visitDate,
        String conclusion,
        String recommendations,
        @JsonProperty("vet_name") String vetName) {}