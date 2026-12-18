package com.example.clinic.service;

import com.example.clinic.dto.WorkDaysRequest;
import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Role;
import com.example.clinic.entity.Schedule;
import com.example.clinic.repository.AppUserRepository;
import com.example.clinic.repository.AppointmentRepository;
import com.example.clinic.repository.ScheduleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScheduleServiceTest {

    private static final Long DOCTOR_ID = 1L;

    @Mock private ScheduleRepository scheduleRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private AppUserRepository userRepository;
    @InjectMocks private ScheduleService scheduleService;

    private final LocalDate day = LocalDate.now().plusDays(5);

    private Schedule interval(LocalDate date, String from, String to) {
        Schedule s = new Schedule();
        s.setWorkDate(date);
        s.setStartTime(LocalTime.parse(from));
        s.setEndTime(LocalTime.parse(to));
        return s;
    }

    private AppUser person(Role role) {
        AppUser u = new AppUser();
        u.setId(DOCTOR_ID);
        u.setRole(role);
        return u;
    }

    private LocalDate nextMonday() {
        return LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    private WorkDaysRequest request(LocalDate from, LocalDate to, List<Integer> days,
                                    String start, String end) {
        return new WorkDaysRequest(DOCTOR_ID, from, to, days,
                start == null ? null : LocalTime.parse(start),
                end == null ? null : LocalTime.parse(end));
    }

    @Test
    void freeSlots_splitsIntervalIntoHalfHourSlots() {
        when(scheduleRepository.findByDoctorIdAndWorkDate(DOCTOR_ID, day))
                .thenReturn(List.of(interval(day, "09:00", "11:00")));

        assertEquals(List.of("09:00", "09:30", "10:00", "10:30"),
                scheduleService.freeSlots(DOCTOR_ID, day));
    }

    @Test
    void freeSlots_excludesBusyTimes() {
        when(scheduleRepository.findByDoctorIdAndWorkDate(DOCTOR_ID, day))
                .thenReturn(List.of(interval(day, "09:00", "11:00")));
        when(appointmentRepository.findBusyTimes(DOCTOR_ID, day))
                .thenReturn(List.of(LocalTime.of(10, 0)));

        assertEquals(List.of("09:00", "09:30", "10:30"),
                scheduleService.freeSlots(DOCTOR_ID, day));
    }

    @Test
    void freeSlots_dropsIncompleteTail() {
        when(scheduleRepository.findByDoctorIdAndWorkDate(DOCTOR_ID, day))
                .thenReturn(List.of(interval(day, "09:00", "10:45")));

        assertEquals(List.of("09:00", "09:30", "10:00"),
                scheduleService.freeSlots(DOCTOR_ID, day));
    }

    @Test
    void freeSlots_pastDateHasNoSlots() {
        LocalDate past = LocalDate.now().minusDays(1);
        when(scheduleRepository.findByDoctorIdAndWorkDate(DOCTOR_ID, past))
                .thenReturn(List.of(interval(past, "09:00", "18:00")));

        assertEquals(List.of(), scheduleService.freeSlots(DOCTOR_ID, past));
    }

    @Test
    void workDays_skipsDaysWithoutFreeSlots() {
        LocalDate other = day.plusDays(1);
        when(scheduleRepository.findByDoctorIdAndWorkDateBetweenOrderByWorkDate(
                eq(DOCTOR_ID), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(interval(day, "09:00", "10:00"), interval(other, "09:00", "10:00")));
        when(scheduleRepository.findByDoctorIdAndWorkDate(DOCTOR_ID, day))
                .thenReturn(List.of(interval(day, "09:00", "10:00")));
        when(scheduleRepository.findByDoctorIdAndWorkDate(DOCTOR_ID, other))
                .thenReturn(List.of());

        assertEquals(List.of(day), scheduleService.workDays(DOCTOR_ID));
    }

    @Test
    void setWorkDays_savesOnlySelectedWeekdays() {
        when(userRepository.findById(DOCTOR_ID)).thenReturn(Optional.of(person(Role.VET)));
        LocalDate monday = nextMonday();

        int count = scheduleService.setWorkDays(
                request(monday, monday.plusDays(6), List.of(1, 2, 3, 4, 5), "09:00", "18:00"));

        assertEquals(5, count);
        verify(scheduleRepository, times(5)).deleteDay(eq(DOCTOR_ID), any(LocalDate.class));
        verify(scheduleRepository, times(5)).save(any(Schedule.class));
    }

    @Test
    void setWorkDays_rejectsEndBeforeStart() {
        when(userRepository.findById(DOCTOR_ID)).thenReturn(Optional.of(person(Role.VET)));
        LocalDate monday = nextMonday();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.setWorkDays(request(monday, monday, List.of(1), "18:00", "09:00")));

        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void setWorkDays_rejectsPastDates() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.setWorkDays(request(LocalDate.now().minusDays(1),
                        LocalDate.now(), List.of(1, 2, 3), "09:00", "18:00")));

        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void setWorkDays_rejectsRangeOverThreeMonths() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.setWorkDays(request(LocalDate.now(),
                        LocalDate.now().plusDays(100), List.of(1), "09:00", "18:00")));

        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void setWorkDays_rejectsNonDoctor() {
        when(userRepository.findById(DOCTOR_ID)).thenReturn(Optional.of(person(Role.USER)));
        LocalDate monday = nextMonday();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.setWorkDays(request(monday, monday, List.of(1), "09:00", "18:00")));

        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void setWorkDays_unknownDoctorReturns404() {
        when(userRepository.findById(DOCTOR_ID)).thenReturn(Optional.empty());
        LocalDate monday = nextMonday();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.setWorkDays(request(monday, monday, List.of(1), "09:00", "18:00")));

        assertEquals(404, ex.getStatusCode().value());
    }

    @Test
    void clearWorkDays_skipsDaysWithAppointments() {
        when(userRepository.findById(DOCTOR_ID)).thenReturn(Optional.of(person(Role.VET)));
        LocalDate monday = nextMonday();
        when(appointmentRepository.findBusyTimes(DOCTOR_ID, monday))
                .thenReturn(List.of(LocalTime.of(10, 0)));

        int count = scheduleService.clearWorkDays(
                request(monday, monday.plusDays(6), List.of(1, 2, 3, 4, 5), null, null));

        assertEquals(4, count);
        verify(scheduleRepository, times(4)).deleteDay(eq(DOCTOR_ID), any(LocalDate.class));
    }

    @Test
    void setWorkDays_rejectsMissingStartTime() {
        when(userRepository.findById(DOCTOR_ID)).thenReturn(Optional.of(person(Role.VET)));
        LocalDate monday = nextMonday();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.setWorkDays(request(monday, monday, List.of(1), null, "18:00")));

        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void setWorkDays_rejectsMissingEndTime() {
        when(userRepository.findById(DOCTOR_ID)).thenReturn(Optional.of(person(Role.VET)));
        LocalDate monday = nextMonday();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.setWorkDays(request(monday, monday, List.of(1), "09:00", null)));

        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void setWorkDays_rejectsEndDateBeforeStartDate() {
        LocalDate monday = nextMonday();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.setWorkDays(
                        request(monday.plusDays(1), monday, List.of(1), "09:00", "18:00")));

        assertEquals(400, ex.getStatusCode().value());
    }
}