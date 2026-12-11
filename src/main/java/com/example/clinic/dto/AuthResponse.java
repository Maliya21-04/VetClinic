package com.example.clinic.dto;

import com.example.clinic.entity.Role;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class AuthResponse {
    private String token;
    private String login;
    private Role role;
}
