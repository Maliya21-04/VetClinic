package com.example.clinic.controller;

import com.example.clinic.dto.*;
import com.example.clinic.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/profile")
@RequiredArgsConstructor
public class ProfileController {
    private final UserService userService;

    @GetMapping
    public UserResponse get(Authentication auth) {
        return userService.getByLogin(auth.getName());
    }

    @PutMapping
    public UserResponse update(@Valid @RequestBody UserUpdateRequest request,
                               Authentication auth) {
        return userService.updateByLogin(auth.getName(), request);
    }
}
