package com.example.clinic.service;

import com.example.clinic.dto.*;
import com.example.clinic.entity.*;
import com.example.clinic.exception.*;
import com.example.clinic.mapper.UserMapper;
import com.example.clinic.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
public class UserService {
    private static final Set<String> SORT_FIELDS =
            Set.of("id", "login", "email", "name", "surname", "role", "createdAt", "birthDate");

    private final AppUserRepository repository;
    private final UserMapper mapper;
    private final PasswordEncoder passwordEncoder;

    public UserResponseList getAll(String search, Role role, String sortBy, String direction) {
        String field = SORT_FIELDS.contains(sortBy) ? sortBy : "id";
        Sort sort = "desc".equalsIgnoreCase(direction)
                ? Sort.by(field).descending() : Sort.by(field).ascending();
        String q = search == null ? "" : search.trim().toLowerCase();

        List<AppUser> users = repository.findAll(sort).stream()
                .filter(u -> role == null || u.getRole() == role)
                .filter(u -> q.isEmpty()
                        || has(u.getName(), q) || has(u.getSurname(), q)
                        || has(u.getLogin(), q) || has(u.getEmail(), q))
                .toList();
        return mapper.toListResponse(users);
    }

    public UserResponse getById(Long id) {
        return mapper.toResponse(find(id));
    }

    @Transactional
    public UserResponse create(UserRequest r) {
        if (repository.existsByLogin(r.getLogin())) {
            throw new LoginAlreadyExistsException("Такой логин уже занят");
        }
        String email = (r.getEmail() == null || r.getEmail().isBlank()) ? null : r.getEmail().trim();
        if (email != null && repository.existsByEmail(email)) {
            throw new LoginAlreadyExistsException("Такая почта уже используется");
        }
        AppUser u = mapper.toEntity(r);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode(r.getPassword()));
        return mapper.toResponse(repository.save(u));
    }

    @Transactional
    public UserResponse updateByAdmin(Long id, UserAdminUpdateRequest r) {
        AppUser u = find(id);
        u.setName(r.getName());
        u.setSurname(r.getSurname());
        return mapper.toResponse(repository.save(u));
    }

    @Transactional
    public UserResponse changeRole(Long id, Role role, String currentLogin) {
        AppUser u = find(id);
        if (u.getLogin().equals(currentLogin)) {
            throw new BadRequestException("Нельзя изменить собственную роль");
        }
        u.setRole(role);
        return mapper.toResponse(repository.save(u));
    }

    @Transactional
    public void delete(Long id, String currentLogin) {
        AppUser u = find(id);
        if (u.getLogin().equals(currentLogin)) {
            throw new BadRequestException("Нельзя удалить самого себя");
        }
        repository.delete(u);
    }

    private AppUser find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Пользователь не найден"));
    }

    private boolean has(String value, String q) {
        return value != null && value.toLowerCase().contains(q);
    }

    public UserResponse getByLogin(String login) {
        return mapper.toResponse(findByLogin(login));
    }

    @Transactional
    public UserResponse updateByLogin(String login, UserUpdateRequest r) {
        AppUser u = findByLogin(login);
        if (!u.getEmail().equalsIgnoreCase(r.getEmail()) && repository.existsByEmail(r.getEmail())) {
            throw new LoginAlreadyExistsException("Такая почта уже используется");
        }
        String oldEmail = u.getEmail() == null ? "" : u.getEmail();
        if (!oldEmail.equalsIgnoreCase(r.getEmail()) && repository.existsByEmail(r.getEmail())) {
            throw new LoginAlreadyExistsException("Такая почта уже используется");
        }
        mapper.updateEntity(u, r);
        return mapper.toResponse(repository.save(u));
    }

    private AppUser findByLogin(String login) {
        return repository.findByLogin(login)
                .orElseThrow(() -> new EntityNotFoundException("Пользователь не найден"));
    }
}
