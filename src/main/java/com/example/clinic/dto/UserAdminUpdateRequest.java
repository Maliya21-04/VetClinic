package com.example.clinic.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class UserAdminUpdateRequest {
    @NotBlank private String name;
    @NotBlank private String surname;
}