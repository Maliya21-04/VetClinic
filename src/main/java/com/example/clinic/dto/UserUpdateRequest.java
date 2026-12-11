package com.example.clinic.dto;

import com.example.clinic.entity.Gender;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDate;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class UserUpdateRequest {
    @NotBlank @Email private String email;
    @NotBlank private String name;
    @NotBlank private String surname;
    @Past @JsonProperty("birth_date") private LocalDate birthDate;
    private Gender gender;
    private String phone;
}
