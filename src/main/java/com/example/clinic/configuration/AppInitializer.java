package com.example.clinic.configuration;

import com.example.clinic.entity.*;
import com.example.clinic.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AppInitializer implements CommandLineRunner {
    private final AppUserRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (repository.findByRole(Role.SUPERADMIN).isEmpty()) {
            AppUser admin = new AppUser();
            admin.setLogin("superadmin");
            admin.setPassword(passwordEncoder.encode("admin12345"));
            admin.setEmail("superadmin@clinic.local");
            admin.setName("Супер");
            admin.setSurname("Админ");
            admin.setRole(Role.SUPERADMIN);
            repository.save(admin);
        }
    }
}
