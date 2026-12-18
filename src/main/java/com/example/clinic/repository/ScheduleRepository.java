package com.example.clinic.repository;

import com.example.clinic.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Schedule s where s.doctor.id = :doctorId and s.workDate = :workDate")
    void deleteDay(@Param("doctorId") Long doctorId, @Param("workDate") LocalDate workDate);

    List<Schedule> findByDoctorIdAndWorkDateBetweenOrderByWorkDate(Long doctorId, LocalDate from, LocalDate to);

    List<Schedule> findByDoctorIdAndWorkDate(Long doctorId, LocalDate date);
}