package com.example.clinic.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.*;

@Entity
@Getter @Setter @NoArgsConstructor
public class MedicalRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Pet pet;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private AppUser doctor;

    @Column(nullable = false)
    private LocalDate recordDate;

    @Column(columnDefinition = "text")
    private String conclusion;

    @Column(columnDefinition = "text")
    private String recommendations;
}
