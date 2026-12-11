package com.example.clinic.service;

import com.example.clinic.dto.*;
import com.example.clinic.entity.*;
import com.example.clinic.exception.*;
import com.example.clinic.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final AppUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse login(LoginRequest r) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(r.getLogin(), r.getPassword()));
        AppUser u = repository.findByLogin(r.getLogin())
                .orElseThrow(() -> new EntityNotFoundException("Пользователь не найден"));
        return new AuthResponse(jwtService.generateToken(u), u.getLogin(), u.getRole());
    }

    public AuthResponse register(RegisterRequest r) {
        if (repository.existsByLogin(r.getLogin())) {
            throw new LoginAlreadyExistsException("Такой логин уже занят");
        }
        if (repository.existsByEmail(r.getEmail())) {
            throw new LoginAlreadyExistsException("Такая почта уже используется");
        }
        AppUser u = new AppUser();
        u.setLogin(r.getLogin());
        u.setPassword(passwordEncoder.encode(r.getPassword()));
        u.setEmail(r.getEmail());
        u.setName(r.getName());
        u.setSurname(r.getSurname());
        u.setBirthDate(r.getBirthDate());
        u.setGender(r.getGender());
        u.setPhone(r.getPhone());
        u.setRole(Role.USER);
        repository.save(u);
        return new AuthResponse(jwtService.generateToken(u), u.getLogin(), u.getRole());
    }
}
