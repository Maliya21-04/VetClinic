package com.example.clinic.dto;

import com.example.clinic.entity.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import java.time.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class UserResponse {
    private Long id;
    private String login;
    private String email;
    private String name;
    private String surname;
    @JsonProperty("birth_date") private LocalDate birthDate;
    private Gender gender;
    private String phone;
    private Role role;
    @JsonProperty("created_at") private LocalDateTime createdAt;
}
