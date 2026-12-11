package com.example.clinic.repository;

import com.example.clinic.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByLogin(String login);
    boolean existsByLogin(String login);
    boolean existsByEmail(String email);
    List<AppUser> findByRole(Role role);
}
