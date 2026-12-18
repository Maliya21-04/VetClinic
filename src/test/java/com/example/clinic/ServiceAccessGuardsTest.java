package com.example.clinic;

import com.example.clinic.dto.AppointmentRequest;
import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Role;
import com.example.clinic.service.AppointmentService;
import com.example.clinic.service.DirectoryService;
import com.example.clinic.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceAccessGuardsTest extends IntegrationTestBase {

    @Autowired private AppointmentService appointmentService;
    @Autowired private DirectoryService directoryService;
    @Autowired private UserService userService;

    private int statusOf(Runnable action) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, action::run);
        return ex.getStatusCode().value();
    }

    @Test
    void vetCannotCreateAppointmentsThroughService() {
        AppUser vet = createUser("vet", Role.VET);
        AppointmentRequest request = new AppointmentRequest(1L, 1L, LocalDate.now().plusDays(1), LocalTime.of(9, 0));

        assertEquals(403, statusOf(() -> appointmentService.create(vet.getLogin(), request)));
    }

    @Test
    void vetCannotUpdateOrDeleteAppointmentsThroughService() {
        AppUser vet = createUser("vet", Role.VET);
        AppointmentRequest request = new AppointmentRequest(1L, 1L, LocalDate.now().plusDays(1), LocalTime.of(9, 0));

        assertEquals(403, statusOf(() -> appointmentService.update(vet.getLogin(), 1L, request)));
        assertEquals(403, statusOf(() -> appointmentService.delete(vet.getLogin(), 1L)));
    }

    @Test
    void nonStaffCannotUseDirectoryServiceMethods() throws Exception {
        for (Role role : new Role[]{Role.USER, Role.VET}) {
            AppUser caller = createUser("caller", role);
            int forbidden = 0;
            for (Method method : DirectoryService.class.getDeclaredMethods()) {
                if (!Modifier.isPublic(method.getModifiers()) || method.isSynthetic()) continue;
                Class<?>[] types = method.getParameterTypes();
                Object[] args = new Object[types.length];
                int strings = 0;
                for (int i = 0; i < types.length; i++) {
                    if (types[i] == String.class) {
                        args[i] = strings == 0 ? caller.getLogin() : (strings == 1 ? "USER" : null);
                        strings++;
                    } else if (types[i] == Long.class) {
                        args[i] = 1L;
                    } else if (types[i] == long.class) {
                        args[i] = 1L;
                    } else if (types[i] == boolean.class) {
                        args[i] = false;
                    } else if (types[i] == int.class) {
                        args[i] = 0;
                    }
                }
                try {
                    method.invoke(directoryService, args);
                } catch (InvocationTargetException ex) {
                    if (ex.getCause() instanceof ResponseStatusException rse
                            && rse.getStatusCode().value() == 403) {
                        forbidden++;
                    }
                }
            }
            assertTrue(forbidden >= 4, "Ожидали минимум 4 запрещенных метода для " + role + ", получили " + forbidden);
        }
    }

    @Test
    void userServiceReturnsUserById() {
        AppUser user = createUser("byid", Role.USER);

        assertNotNull(userService.getById(user.getId()));
        assertThrows(RuntimeException.class, () -> userService.getById(999999L));
    }
}