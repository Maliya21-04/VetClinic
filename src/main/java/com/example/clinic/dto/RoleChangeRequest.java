package com.example.clinic.dto;

import com.example.clinic.entity.Role;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class RoleChangeRequest {
    @NotNull private Role role;
}
