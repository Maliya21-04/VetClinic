package com.example.clinic.controller;

import com.example.clinic.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/schedule")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @GetMapping("/days")
    public Map<String, Object> days(@RequestParam("doctor_id") Long doctorId) {
        List<LocalDate> days = scheduleService.workDays(doctorId);
        return Map.of("response", days);
    }

    @GetMapping("/slots")
    public Map<String, Object> slots(@RequestParam("doctor_id") Long doctorId,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        List<String> slots = scheduleService.freeSlots(doctorId, date);
        return Map.of("response", slots);
    }
}