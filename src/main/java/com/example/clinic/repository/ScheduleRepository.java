package com.example.clinic.repository;

import com.example.clinic.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.*;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {
    List<Schedule> findByWorkDateBetween(LocalDate from, LocalDate to);
    List<Schedule> findByDoctorIdAndWorkDateBetween(Long doctorId, LocalDate from, LocalDate to);
    Optional<Schedule> findByDoctorIdAndWorkDate(Long doctorId, LocalDate workDate);
}
