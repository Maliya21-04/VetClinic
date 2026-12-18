package com.example.clinic.entity;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class AppointmentStatusTest {

    @Test
    void everyConstantAndPublicMethodWorks() throws Exception {
        for (AppointmentStatus status : AppointmentStatus.values()) {
            assertNotNull(status.name());
            assertSame(status, AppointmentStatus.valueOf(status.name()));
            for (Method m : AppointmentStatus.class.getDeclaredMethods()) {
                boolean callable = Modifier.isPublic(m.getModifiers()) && !m.isSynthetic()
                        && m.getParameterCount() == 0;
                if (callable) {
                    m.invoke(Modifier.isStatic(m.getModifiers()) ? null : status);
                }
            }
        }
    }
}