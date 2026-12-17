package com.example.clinic.repository;

import com.example.clinic.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @Query("""
            select a from Appointment a
            join fetch a.pet p join fetch p.owner o join fetch a.doctor d
            where d.id = :doctorId and a.appointmentDate >= :from and a.appointmentDate < :to
            order by a.appointmentDate, a.appointmentTime
            """)
    List<Appointment> findForDoctor(@Param("doctorId") Long doctorId,
                                    @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select a from Appointment a
            join fetch a.pet p join fetch p.owner o join fetch a.doctor d
            where o.id = :ownerId and a.appointmentDate >= :from and a.appointmentDate < :to
            order by a.appointmentDate, a.appointmentTime
            """)
    List<Appointment> findForOwner(@Param("ownerId") Long ownerId,
                                   @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select a from Appointment a
            join fetch a.pet p join fetch p.owner o join fetch a.doctor d
            where a.appointmentDate >= :from and a.appointmentDate < :to
            order by a.appointmentDate, a.appointmentTime
            """)
    List<Appointment> findAllBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select a.appointmentTime from Appointment a
            where a.doctor.id = :doctorId and a.appointmentDate = :date and a.status <> 'CANCELLED'
            """)
    List<LocalTime> findBusyTimes(@Param("doctorId") Long doctorId, @Param("date") LocalDate date);
}