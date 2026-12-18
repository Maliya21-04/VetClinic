package com.example.clinic;

import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Appointment;
import com.example.clinic.entity.Role;
import com.example.clinic.repository.AppointmentRepository;
import com.example.clinic.repository.PetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AppointmentIntegrationTest extends IntegrationTestBase {

    @Autowired private PetRepository petRepository;
    @Autowired private AppointmentRepository appointmentRepository;
    private final LocalDate date = LocalDate.now().plusDays(2);
    private AppUser vet;
    private String adminToken;
    private String vetToken;
    private String ownerToken;
    private String strangerToken;
    private long petId;

    @BeforeEach
    void setUp() throws Exception {
        vet = createUser("vet", Role.VET);
        vetToken = tokenFor(vet);
        adminToken = tokenFor(createUser("admin", Role.ADMIN));
        ownerToken = tokenFor(createUser("owner", Role.USER));
        strangerToken = tokenFor(createUser("stranger", Role.USER));

        petId = idOf(post("/api/v1/pets", ownerToken,
                json("name", "Барсик", "species", "Кошка", "gender", "MALE")));

        post("/api/v1/schedule/work-days", adminToken, json(
                "doctor_id", vet.getId(),
                "date_from", LocalDate.now().plusDays(1).toString(),
                "date_to", LocalDate.now().plusDays(7).toString(),
                "weekdays", List.of(1, 2, 3, 4, 5, 6, 7),
                "start_time", "09:00",
                "end_time", "11:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(7));
    }

    private String booking(String time) {
        return json("pet_id", petId, "doctor_id", vet.getId(), "date", date.toString(), "time", time);
    }

    private String booking(long petId, long doctorId, String time) {
        return json("pet_id", petId, "doctor_id", doctorId, "date", date.toString(), "time", time);
    }

    private String slotsUrl() {
        return "/api/v1/schedule/slots?doctor_id=" + vet.getId() + "&date=" + date;
    }

    @Test
    void workDaysCreateHalfHourSlots() throws Exception {
        get(slotsUrl(), ownerToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response", hasSize(4)))
                .andExpect(jsonPath("$.response", hasItem("09:00")));
    }

    @Test
    void bookedSlotDisappearsFromFreeSlots() throws Exception {
        post("/api/v1/appointments", ownerToken, booking("09:00"))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.status").value("NEW"));

        get(slotsUrl(), ownerToken)
                .andExpect(jsonPath("$.response", hasSize(3)))
                .andExpect(jsonPath("$.response", not(hasItem("09:00"))));
    }

    @Test
    void takenSlotReturns409() throws Exception {
        post("/api/v1/appointments", ownerToken, booking("09:00")).andExpect(status().is2xxSuccessful());

        post("/api/v1/appointments", ownerToken, booking("09:00")).andExpect(status().isConflict());
    }

    @Test
    void bookingOutsideScheduleReturns409() throws Exception {
        String body = json("pet_id", petId, "doctor_id", vet.getId(),
                "date", LocalDate.now().plusDays(40).toString(), "time", "09:00");

        post("/api/v1/appointments", ownerToken, body).andExpect(status().isConflict());
    }

    @Test
    void ownerMovesAppointmentAndOldSlotBecomesFree() throws Exception {
        long id = idOf(post("/api/v1/appointments", ownerToken, booking("09:00")));

        put("/api/v1/appointments/" + id, ownerToken, booking("10:00"))
                .andExpect(status().is2xxSuccessful());

        get(slotsUrl(), ownerToken)
                .andExpect(jsonPath("$.response", hasItem("09:00")))
                .andExpect(jsonPath("$.response", not(hasItem("10:00"))));
    }

    @Test
    void ownerDeletesAppointmentAndSlotReturns() throws Exception {
        long id = idOf(post("/api/v1/appointments", ownerToken, booking("09:00")));

        delete("/api/v1/appointments/" + id, ownerToken).andExpect(status().isNoContent());

        get(slotsUrl(), ownerToken).andExpect(jsonPath("$.response", hasSize(4)));
    }

    @Test
    void completedAppointmentCannotBeChanged() throws Exception {
        long id = idOf(post("/api/v1/appointments", ownerToken, booking("09:00")));

        patch("/api/v1/appointments/" + id + "/status", vetToken, json("status", "DONE"))
                .andExpect(status().is2xxSuccessful());

        put("/api/v1/appointments/" + id, ownerToken, booking("10:00")).andExpect(status().isBadRequest());
        delete("/api/v1/appointments/" + id, ownerToken).andExpect(status().isBadRequest());
    }

    @Test
    void strangerCannotChangeForeignAppointment() throws Exception {
        long id = idOf(post("/api/v1/appointments", ownerToken, booking("09:00")));

        put("/api/v1/appointments/" + id, strangerToken, booking("10:00")).andExpect(status().isNotFound());
        delete("/api/v1/appointments/" + id, strangerToken).andExpect(status().isNotFound());
    }

    @Test
    void ownerCannotSetWorkDays() throws Exception {
        post("/api/v1/schedule/work-days", ownerToken, json(
                "doctor_id", vet.getId(),
                "date_from", date.toString(), "date_to", date.toString(),
                "weekdays", List.of(1, 2, 3, 4, 5, 6, 7),
                "start_time", "09:00", "end_time", "18:00"))
                .andExpect(status().isForbidden());
    }

    @Test
    void workDaysWithEndBeforeStartReturns400() throws Exception {
        post("/api/v1/schedule/work-days", adminToken, json(
                "doctor_id", vet.getId(),
                "date_from", date.toString(), "date_to", date.toString(),
                "weekdays", List.of(1, 2, 3, 4, 5, 6, 7),
                "start_time", "18:00", "end_time", "09:00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void daysEndpointListsWorkDaysWithFreeSlots() throws Exception {
        get("/api/v1/schedule/days?doctor_id=" + vet.getId(), ownerToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response", hasSize(7)))
                .andExpect(jsonPath("$.response", hasItem(date.toString())));
    }

    @Test
    void clearWorkDaysKeepsDaysWithAppointments() throws Exception {
        post("/api/v1/appointments", ownerToken, booking("09:00")).andExpect(status().is2xxSuccessful());

        post("/api/v1/schedule/work-days/clear", adminToken, json(
                "doctor_id", vet.getId(),
                "date_from", LocalDate.now().plusDays(1).toString(),
                "date_to", LocalDate.now().plusDays(7).toString(),
                "weekdays", List.of(1, 2, 3, 4, 5, 6, 7)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(6));

        get("/api/v1/schedule/days?doctor_id=" + vet.getId(), ownerToken)
                .andExpect(jsonPath("$.response", hasSize(1)))
                .andExpect(jsonPath("$.response", hasItem(date.toString())));
    }

    @Test
    void ownerCannotClearWorkDays() throws Exception {
        post("/api/v1/schedule/work-days/clear", ownerToken, json(
                "doctor_id", vet.getId(),
                "date_from", date.toString(), "date_to", date.toString(),
                "weekdays", List.of(1, 2, 3, 4, 5, 6, 7)))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateWithForeignOrMissingEntitiesIsRejected() throws Exception {
        long strangerPet = idOf(post("/api/v1/pets", strangerToken,
                json("name", "Чужой", "species", "Кошка", "gender", "MALE")));
        long id = idOf(post("/api/v1/appointments", ownerToken, booking(petId, vet.getId(), "09:00")));

        put("/api/v1/appointments/" + id, ownerToken, booking(strangerPet, vet.getId(), "10:00"))
                .andExpect(status().isNotFound());
        put("/api/v1/appointments/" + id, ownerToken, booking(999999, vet.getId(), "10:00"))
                .andExpect(status().isNotFound());
        put("/api/v1/appointments/" + id, ownerToken, booking(petId, 999999, "10:00"))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminCancelsAndRestoresAppointment() throws Exception {
        long id = idOf(post("/api/v1/appointments", ownerToken, booking(petId, vet.getId(), "09:00")));

        patch("/api/v1/appointments/" + id + "/status", adminToken, json("status", "CANCELLED"))
                .andExpect(status().is2xxSuccessful());
        patch("/api/v1/appointments/" + id + "/status", adminToken, json("status", "CONFIRMED"))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    void adminCannotDeleteCompletedAppointment() throws Exception {
        long id = idOf(post("/api/v1/appointments", ownerToken, booking(petId, vet.getId(), "09:00")));
        patch("/api/v1/appointments/" + id + "/status", vetToken, json("status", "DONE"))
                .andExpect(status().is2xxSuccessful());

        delete("/api/v1/appointments/" + id, adminToken).andExpect(status().isBadRequest());
    }

    @Test
    void legacyStatusesAreShownAsCurrentOnes() throws Exception {
        for (String legacy : new String[]{"ACTIVE", "COMPLETED"}) {
            Appointment a = new Appointment();
            a.setPet(petRepository.findById(petId).orElseThrow());
            a.setDoctor(vet);
            a.setAppointmentDate(date);
            a.setAppointmentTime("ACTIVE".equals(legacy) ? LocalTime.of(10, 0) : LocalTime.of(10, 30));
            a.setStatus(legacy);
            appointmentRepository.save(a);
        }

        get("/api/v1/appointments?from=" + date + "&to=" + date.plusDays(1), adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..status", everyItem(anyOf(
                        is("NEW"), is("CONFIRMED"), is("DONE"), is("CANCELLED")))));
    }

    @Test
    void invalidPeriodIsRejectedAndBoundariesAreAllowed() throws Exception {
        String from = date.toString();

        get("/api/v1/appointments?from=" + from + "&to=" + from, ownerToken)
                .andExpect(status().isBadRequest());
        get("/api/v1/appointments?from=" + date.plusDays(5) + "&to=" + from, ownerToken)
                .andExpect(status().isBadRequest());
        get("/api/v1/appointments?from=" + from + "&to=" + date.plusDays(63), ownerToken)
                .andExpect(status().isBadRequest());

        get("/api/v1/appointments?from=" + from + "&to=" + date.plusDays(1), ownerToken)
                .andExpect(status().isOk());
        get("/api/v1/appointments?from=" + from + "&to=" + date.plusDays(62), ownerToken)
                .andExpect(status().isOk());
    }
}