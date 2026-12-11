package com.example.clinic.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.*;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(
        columnNames = {"doctor_id", "appointment_date", "appointment_time"}))
@Getter @Setter @NoArgsConstructor
public class Appointment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Pet pet;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private AppUser doctor;

    @Column(nullable = false)
    private LocalDate appointmentDate;

    @Column(nullable = false)
    private LocalTime appointmentTime;

    @Enumerated(EnumType.STRING)
    private AppointmentStatus status = AppointmentStatus.PENDING;

    private LocalDateTime createdAt = LocalDateTime.now();
}
