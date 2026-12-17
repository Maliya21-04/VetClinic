package com.example.clinic.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record PetResponse(
        Long id,
        String name,
        String species,
        String breed,
        @JsonProperty("birth_date") LocalDate birthDate,
        String gender,
        @JsonProperty("owner_id") Long ownerId,
        @JsonProperty("owner_name") String ownerName) {}