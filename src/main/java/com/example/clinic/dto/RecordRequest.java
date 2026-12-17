package com.example.clinic.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record RecordRequest(
        @JsonProperty("visit_date") LocalDate visitDate,
        @NotBlank(message = "Укажите заключение") @Size(max = 200, message = "Заключение не длиннее 200 символов") String conclusion,
        @Size(max = 2000, message = "Рекомендации не длиннее 2000 символов") String recommendations) {}