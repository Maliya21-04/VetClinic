package com.example.clinic.repository;

import com.example.clinic.entity.AppUser;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DirectoryRepository extends JpaRepository<AppUser, Long> {

    @Query("""
            select u from AppUser u
            where cast(u.role as string) = :role
              and (lower(u.name) like :q or lower(u.surname) like :q or lower(u.login) like :q
                   or lower(coalesce(u.email, '')) like :q or lower(coalesce(u.phone, '')) like :q)
            """)
    List<AppUser> searchByRole(@Param("role") String role, @Param("q") String q, Sort sort);
}