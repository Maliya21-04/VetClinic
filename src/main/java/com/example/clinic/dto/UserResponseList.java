package com.example.clinic.dto;

import lombok.*;
import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class UserResponseList {
    private List<UserResponse> response;
    private int totalCount;
}
