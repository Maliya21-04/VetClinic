package com.example.clinic.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

public record AppointmentResponse(
        Long id,
        @JsonProperty("start_time") LocalDateTime startTime,
        String status,
        @JsonProperty("pet_id") Long petId,
        @JsonProperty("pet_name") String petName,
        @JsonProperty("owner_name") String ownerName,
        @JsonProperty("doctor_name") String doctorName,
        @JsonProperty("doctor_id") Long doctorId) {}