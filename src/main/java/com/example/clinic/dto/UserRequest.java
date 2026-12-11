package com.example.clinic.dto;

import com.example.clinic.entity.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDate;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class UserRequest {
    @NotBlank @Size(min = 3, max = 50) private String login;
    @NotBlank @Size(min = 6, max = 100) private String password;
    @NotBlank @Email private String email;
    @NotBlank private String name;
    @NotBlank private String surname;
    @Past @JsonProperty("birth_date") private LocalDate birthDate;
    private Gender gender;
    private String phone;
    @NotNull private Role role;
}
