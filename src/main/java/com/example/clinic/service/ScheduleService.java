package com.example.clinic.service;

import com.example.clinic.entity.Schedule;
import com.example.clinic.repository.AppointmentRepository;
import com.example.clinic.repository.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
@RequiredArgsConstructor
public class ScheduleService {

    private static final int SLOT_MINUTES = 30;
    private static final int DAYS_AHEAD = 60;
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    private final ScheduleRepository scheduleRepository;
    private final AppointmentRepository appointmentRepository;

    @Transactional(readOnly = true)
    public List<LocalDate> workDays(Long doctorId) {
        LocalDate today = LocalDate.now();
        return scheduleRepository
                .findByDoctorIdAndWorkDateBetweenOrderByWorkDate(doctorId, today, today.plusDays(DAYS_AHEAD))
                .stream()
                .map(Schedule::getWorkDate)
                .distinct()
                .filter(d -> !freeTimes(doctorId, d).isEmpty())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> freeSlots(Long doctorId, LocalDate date) {
        return freeTimes(doctorId, date).stream().map(t -> t.format(HM)).toList();
    }

    private Set<LocalTime> freeTimes(Long doctorId, LocalDate date) {
        Set<LocalTime> busy = new HashSet<>(appointmentRepository.findBusyTimes(doctorId, date));
        LocalDateTime now = LocalDateTime.now();
        Set<LocalTime> result = new TreeSet<>();

        for (Schedule s : scheduleRepository.findByDoctorIdAndWorkDate(doctorId, date)) {
            int start = s.getStartTime().toSecondOfDay() / 60;
            int end = s.getEndTime().toSecondOfDay() / 60;
            for (int m = start; m + SLOT_MINUTES <= end; m += SLOT_MINUTES) {
                LocalTime t = LocalTime.of(m / 60, m % 60);
                if (!busy.contains(t) && LocalDateTime.of(date, t).isAfter(now)) {
                    result.add(t);
                }
            }
        }
        return result;
    }
}