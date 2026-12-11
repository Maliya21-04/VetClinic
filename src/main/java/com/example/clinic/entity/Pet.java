package com.example.clinic.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.*;

@Entity
@Getter @Setter @NoArgsConstructor
public class Pet {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private AppUser owner;

    @Column(nullable = false)
    private String name;

    private String species;
    private String breed;
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    private Gender gender;
}
