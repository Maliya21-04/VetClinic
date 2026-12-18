package com.example.clinic.service;

import com.example.clinic.dto.WorkDaysRequest;
import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Schedule;
import com.example.clinic.repository.AppUserRepository;
import com.example.clinic.repository.AppointmentRepository;
import com.example.clinic.repository.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.temporal.ChronoUnit;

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
    private final AppUserRepository userRepository;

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

    @Transactional
    public int setWorkDays(WorkDaysRequest r) {
        AppUser doctor = checkDoctor(r);
        if (r.startTime() == null || r.endTime() == null
                || r.endTime().isBefore(r.startTime().plusMinutes(SLOT_MINUTES))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Время окончания должно быть позже начала не менее чем на 30 минут");
        }
        int count = 0;
        for (LocalDate d = r.dateFrom(); !d.isAfter(r.dateTo()); d = d.plusDays(1)) {
            if (!r.weekdays().contains(d.getDayOfWeek().getValue())) continue;
            scheduleRepository.deleteDay(doctor.getId(), d);
            Schedule s = new Schedule();
            s.setDoctor(doctor);
            s.setWorkDate(d);
            s.setStartTime(r.startTime());
            s.setEndTime(r.endTime());
            scheduleRepository.save(s);
            count++;
        }
        return count;
    }

    @Transactional
    public int clearWorkDays(WorkDaysRequest r) {
        AppUser doctor = checkDoctor(r);
        int count = 0;
        for (LocalDate d = r.dateFrom(); !d.isAfter(r.dateTo()); d = d.plusDays(1)) {
            if (!r.weekdays().contains(d.getDayOfWeek().getValue())) continue;
            if (!appointmentRepository.findBusyTimes(doctor.getId(), d).isEmpty()) continue;
            scheduleRepository.deleteDay(doctor.getId(), d);
            count++;
        }
        return count;
    }

    private AppUser checkDoctor(WorkDaysRequest r) {
        if (r.dateTo().isBefore(r.dateFrom())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Дата окончания раньше даты начала");
        }
        if (r.dateFrom().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Нельзя менять график за прошедшие дни");
        }
        if (ChronoUnit.DAYS.between(r.dateFrom(), r.dateTo()) > 92) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Период не должен превышать трех месяцев");
        }
        AppUser doctor = userRepository.findById(r.doctorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Врач не найден"));
        if (!"VET".equals(String.valueOf(doctor.getRole()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Выбранный пользователь не является врачом");
        }
        return doctor;
    }
}