package com.example.clinic.service;

import com.example.clinic.entity.AppUser;
import com.example.clinic.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final AppUserRepository repository;

    @Override
    public UserDetails loadUserByUsername(String login) {
        AppUser u = repository.findByLogin(login)
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден"));
        return User.withUsername(u.getLogin())
                .password(u.getPassword())
                .roles(u.getRole().name())
                .build();
    }
}
