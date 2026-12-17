package com.example.clinic.service;

import com.example.clinic.dto.AppointmentRequest;
import com.example.clinic.dto.AppointmentResponse;
import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Appointment;
import com.example.clinic.entity.Pet;
import com.example.clinic.repository.AppUserRepository;
import com.example.clinic.repository.AppointmentRepository;
import com.example.clinic.repository.PetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private static final Set<String> STATUSES = Set.of("NEW", "CONFIRMED", "DONE", "CANCELLED");

    private final AppointmentRepository appointmentRepository;
    private final AppUserRepository userRepository;
    private final PetRepository petRepository;
    private final ScheduleService scheduleService;

    @Transactional(readOnly = true)
    public List<AppointmentResponse> list(String login, LocalDate from, LocalDate to) {
        AppUser me = currentUser(login);
        if (!to.isAfter(from) || ChronoUnit.DAYS.between(from, to) > 62) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Некорректный период дат");
        }
        String role = String.valueOf(me.getRole());

        List<Appointment> found;
        if ("VET".equals(role)) {
            found = appointmentRepository.findForDoctor(me.getId(), from, to);
        } else if ("USER".equals(role)) {
            found = appointmentRepository.findForOwner(me.getId(), from, to);
        } else {
            found = appointmentRepository.findAllBetween(from, to);
        }
        return found.stream().map(this::toResponse).toList();
    }

    @Transactional
    public AppointmentResponse changeStatus(String login, Long id, String status) {
        AppUser me = currentUser(login);
        String role = String.valueOf(me.getRole());
        if (!"VET".equals(role) && !"ADMIN".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Недостаточно прав для этого действия");
        }
        String value = status.trim().toUpperCase();
        if (!STATUSES.contains(value)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Неизвестный статус приема");
        }
        Appointment a = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Запись не найдена"));
        if ("VET".equals(role) && !a.getDoctor().getId().equals(me.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Запись не найдена");
        }
        a.setStatus(value);
        return toResponse(appointmentRepository.save(a));
    }

    private AppUser currentUser(String login) {
        return userRepository.findByLogin(login)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Необходимо войти в систему"));
    }

    private String normalize(String status) {
        if (status == null) return "NEW";
        return switch (status.trim().toUpperCase()) {
            case "ACTIVE" -> "CONFIRMED";
            case "COMPLETED" -> "DONE";
            case "CANCELED" -> "CANCELLED";
            default -> status.trim().toUpperCase();
        };
    }

    private AppointmentResponse toResponse(Appointment a) {
        AppUser owner = a.getPet().getOwner();
        AppUser doctor = a.getDoctor();
        LocalTime time = a.getAppointmentTime() == null ? LocalTime.MIDNIGHT : a.getAppointmentTime();
        return new AppointmentResponse(a.getId(), LocalDateTime.of(a.getAppointmentDate(), time),
                normalize(a.getStatus()), a.getPet().getId(), a.getPet().getName(),
                owner.getName() + " " + owner.getSurname(),
                doctor.getName() + " " + doctor.getSurname(),
                doctor.getId());
    }

    @Transactional
    public AppointmentResponse create(String login, AppointmentRequest r) {
        AppUser me = currentUser(login);
        String role = String.valueOf(me.getRole());
        if (!"ADMIN".equals(role) && !"USER".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Недостаточно прав для этого действия");
        }
        Pet pet = petRepository.findById(r.petId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Питомец не найден"));
        if ("USER".equals(role) && !pet.getOwner().getId().equals(me.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Питомец не найден");
        }
        AppUser doctor = userRepository.findById(r.doctorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Врач не найден"));
        if (!"VET".equals(String.valueOf(doctor.getRole()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Выбранный пользователь не является врачом");
        }

        String hm = r.time().format(DateTimeFormatter.ofPattern("HH:mm"));
        if (!scheduleService.freeSlots(doctor.getId(), r.date()).contains(hm)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Это время недоступно для записи");
        }

        Appointment a = new Appointment();
        a.setPet(pet);
        a.setDoctor(doctor);
        a.setAppointmentDate(r.date());
        a.setAppointmentTime(LocalTime.parse(hm));
        a.setStatus("ADMIN".equals(role) ? "CONFIRMED" : "NEW");
        return toResponse(appointmentRepository.save(a));
    }

    @Transactional
    public AppointmentResponse update(String login, Long id, AppointmentRequest r) {
        AppUser me = currentUser(login);
        Appointment a = findOwned(me, id);

        if ("DONE".equals(normalize(a.getStatus()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Завершенный прием изменить нельзя");
        }
        LocalTime oldTime = a.getAppointmentTime() == null ? LocalTime.MIDNIGHT : a.getAppointmentTime();
        if (LocalDateTime.of(a.getAppointmentDate(), oldTime).isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Нельзя изменить прошедшую запись");
        }

        Pet pet = petRepository.findById(r.petId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Питомец не найден"));
        if ("USER".equals(String.valueOf(me.getRole())) && !pet.getOwner().getId().equals(me.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Питомец не найден");
        }
        AppUser doctor = userRepository.findById(r.doctorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Врач не найден"));
        if (!"VET".equals(String.valueOf(doctor.getRole()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Выбранный пользователь не является врачом");
        }

        DateTimeFormatter hm = DateTimeFormatter.ofPattern("HH:mm");
        String newTime = r.time().format(hm);
        boolean unchanged = a.getDoctor().getId().equals(doctor.getId())
                && a.getAppointmentDate().equals(r.date())
                && oldTime.format(hm).equals(newTime);
        if (!unchanged && !scheduleService.freeSlots(doctor.getId(), r.date()).contains(newTime)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Это время недоступно для записи");
        }

        a.setPet(pet);
        a.setDoctor(doctor);
        a.setAppointmentDate(r.date());
        a.setAppointmentTime(LocalTime.parse(newTime));
        if ("USER".equals(String.valueOf(me.getRole()))) {
            a.setStatus("NEW");
        }
        return toResponse(appointmentRepository.save(a));
    }

    @Transactional
    public void delete(String login, Long id) {
        AppUser me = currentUser(login);
        Appointment a = findOwned(me, id);
        if ("DONE".equals(normalize(a.getStatus()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Завершенный прием удалить нельзя");
        }
        appointmentRepository.delete(a);
    }

    private Appointment findOwned(AppUser me, Long id) {
        String role = String.valueOf(me.getRole());
        if (!"ADMIN".equals(role) && !"USER".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Недостаточно прав для этого действия");
        }
        Appointment a = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Запись не найдена"));
        if ("USER".equals(role) && !a.getPet().getOwner().getId().equals(me.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Запись не найдена");
        }
        return a;
    }
}