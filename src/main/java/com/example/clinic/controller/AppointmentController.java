package com.example.clinic.controller;

import com.example.clinic.dto.AppointmentRequest;
import com.example.clinic.dto.AppointmentResponse;
import com.example.clinic.dto.StatusRequest;
import com.example.clinic.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    @GetMapping
    public Map<String, Object> list(Authentication auth,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        List<AppointmentResponse> list = appointmentService.list(auth.getName(), from, to);
        return Map.of("response", list, "totalCount", list.size());
    }

    @PatchMapping("/{id}/status")
    public AppointmentResponse status(Authentication auth, @PathVariable Long id,
                                      @Valid @RequestBody StatusRequest request) {
        return appointmentService.changeStatus(auth.getName(), id, request.status());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse create(Authentication auth, @Valid @RequestBody AppointmentRequest request) {
        return appointmentService.create(auth.getName(), request);
    }

    @PutMapping("/{id}")
    public AppointmentResponse update(Authentication auth, @PathVariable Long id,
                                      @Valid @RequestBody AppointmentRequest request) {
        return appointmentService.update(auth.getName(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication auth, @PathVariable Long id) {
        appointmentService.delete(auth.getName(), id);
    }
}