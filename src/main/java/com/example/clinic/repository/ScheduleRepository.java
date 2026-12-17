package com.example.clinic.repository;

import com.example.clinic.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    List<Schedule> findByDoctorIdAndWorkDateBetweenOrderByWorkDate(Long doctorId, LocalDate from, LocalDate to);

    List<Schedule> findByDoctorIdAndWorkDate(Long doctorId, LocalDate date);
}