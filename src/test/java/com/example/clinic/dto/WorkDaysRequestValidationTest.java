package com.example.clinic.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkDaysRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private WorkDaysRequest build(Long doctorId, List<Integer> weekdays) {
        return new WorkDaysRequest(doctorId, LocalDate.now(), LocalDate.now().plusDays(7),
                weekdays, LocalTime.of(9, 0), LocalTime.of(18, 0));
    }

    @Test
    void validRequestHasNoViolations() {
        assertTrue(validator.validate(build(1L, List.of(1, 2))).isEmpty());
    }

    @Test
    void missingDoctorIsRejected() {
        assertEquals(1, validator.validate(build(null, List.of(1))).size());
    }

    @Test
    void emptyWeekdaysAreRejected() {
        assertEquals(1, validator.validate(build(1L, List.of())).size());
    }
}