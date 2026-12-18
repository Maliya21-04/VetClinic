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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AppointmentRulesIntegrationTest extends IntegrationTestBase {

    @Autowired private PetRepository petRepository;
    @Autowired private AppointmentRepository appointmentRepository;

    private final LocalDate date = LocalDate.now().plusDays(2);
    private AppUser vet;
    private AppUser admin;
    private String adminToken;
    private String vetToken;
    private String otherVetToken;
    private String ownerToken;
    private String strangerToken;
    private long petId;

    @BeforeEach
    void setUp() throws Exception {
        vet = createUser("vet", Role.VET);
        vetToken = tokenFor(vet);
        otherVetToken = tokenFor(createUser("vet2", Role.VET));
        admin = createUser("admin", Role.ADMIN);
        adminToken = tokenFor(admin);
        ownerToken = tokenFor(createUser("owner", Role.USER));
        strangerToken = tokenFor(createUser("stranger", Role.USER));
        petId = idOf(post("/api/v1/pets", ownerToken,
                json("name", "Барсик", "species", "Кошка", "gender", "MALE")));
        post("/api/v1/schedule/work-days", adminToken, json(
                "doctor_id", vet.getId(),
                "date_from", LocalDate.now().plusDays(1).toString(),
                "date_to", LocalDate.now().plusDays(7).toString(),
                "weekdays", List.of(1, 2, 3, 4, 5, 6, 7),
                "start_time", "09:00", "end_time", "11:00")).andExpect(status().isOk());
    }

    private String booking(long pet, long doctor, String time) {
        return json("pet_id", pet, "doctor_id", doctor, "date", date.toString(), "time", time);
    }

    private String slotsUrl() {
        return "/api/v1/schedule/slots?doctor_id=" + vet.getId() + "&date=" + date;
    }

    @Test
    void adminBookingIsConfirmedImmediately() throws Exception {
        post("/api/v1/appointments", adminToken, booking(petId, vet.getId(), "09:00"))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void bookingWithMissingPetOrDoctorReturns404() throws Exception {
        post("/api/v1/appointments", ownerToken, booking(999999, vet.getId(), "09:00"))
                .andExpect(status().isNotFound());
        post("/api/v1/appointments", ownerToken, booking(petId, 999999, "09:00"))
                .andExpect(status().isNotFound());
    }

    @Test
    void bookingWithNonDoctorIsRejected() throws Exception {
        post("/api/v1/appointments", ownerToken, booking(petId, admin.getId(), "09:00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void strangerCannotBookForeignPet() throws Exception {
        post("/api/v1/appointments", strangerToken, booking(petId, vet.getId(), "09:00"))
                .andExpect(status().isNotFound());
    }

    @Test
    void vetCannotCreateAppointments() throws Exception {
        post("/api/v1/appointments", vetToken, booking(petId, vet.getId(), "09:00"))
                .andExpect(status().isForbidden());
    }

    @Test
    void changingOrDeletingMissingAppointmentReturns404() throws Exception {
        put("/api/v1/appointments/999999", ownerToken, booking(petId, vet.getId(), "10:00"))
                .andExpect(status().isNotFound());
        delete("/api/v1/appointments/999999", ownerToken).andExpect(status().isNotFound());
    }

    @Test
    void adminEditsAndDeletesForeignAppointment() throws Exception {
        long id = idOf(post("/api/v1/appointments", ownerToken, booking(petId, vet.getId(), "09:00")));

        put("/api/v1/appointments/" + id, adminToken, booking(petId, vet.getId(), "10:00"))
                .andExpect(status().is2xxSuccessful());
        delete("/api/v1/appointments/" + id, adminToken).andExpect(status().isNoContent());
    }

    @Test
    void movingToTakenSlotIsConflict() throws Exception {
        post("/api/v1/appointments", adminToken, booking(petId, vet.getId(), "10:00"))
                .andExpect(status().is2xxSuccessful());
        long id = idOf(post("/api/v1/appointments", ownerToken, booking(petId, vet.getId(), "09:00")));

        put("/api/v1/appointments/" + id, ownerToken, booking(petId, vet.getId(), "10:00"))
                .andExpect(status().isConflict());
    }

    @Test
    void pastAppointmentCannotBeEdited() throws Exception {
        Appointment past = new Appointment();
        past.setPet(petRepository.findById(petId).orElseThrow());
        past.setDoctor(vet);
        past.setAppointmentDate(LocalDate.now().minusDays(1));
        past.setAppointmentTime(LocalTime.of(10, 0));
        past.setStatus("NEW");
        past = appointmentRepository.save(past);

        put("/api/v1/appointments/" + past.getId(), ownerToken, booking(petId, vet.getId(), "09:00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void vetChangesStatusOfOwnAppointment() throws Exception {
        long id = idOf(post("/api/v1/appointments", ownerToken, booking(petId, vet.getId(), "09:00")));

        patch("/api/v1/appointments/" + id + "/status", vetToken, json("status", "CONFIRMED"))
                .andExpect(status().is2xxSuccessful());
        patch("/api/v1/appointments/" + id + "/status", vetToken, json("status", "DONE"))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    void invalidStatusIsRejected() throws Exception {
        long id = idOf(post("/api/v1/appointments", ownerToken, booking(petId, vet.getId(), "09:00")));

        patch("/api/v1/appointments/" + id + "/status", vetToken, json("status", "BOGUS"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ownerAndForeignVetCannotChangeStatus() throws Exception {
        long id = idOf(post("/api/v1/appointments", ownerToken, booking(petId, vet.getId(), "09:00")));

        patch("/api/v1/appointments/" + id + "/status", ownerToken, json("status", "DONE"))
                .andExpect(status().isForbidden());
        patch("/api/v1/appointments/" + id + "/status", otherVetToken, json("status", "DONE"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void cancelledAppointmentFreesTheSlot() throws Exception {
        long id = idOf(post("/api/v1/appointments", ownerToken, booking(petId, vet.getId(), "09:00")));

        patch("/api/v1/appointments/" + id + "/status", vetToken, json("status", "CANCELLED"))
                .andExpect(status().is2xxSuccessful());

        get(slotsUrl(), ownerToken).andExpect(jsonPath("$.response", hasItem("09:00")));
    }

    @Test
    void listIsFilteredByRole() throws Exception {
        post("/api/v1/appointments", ownerToken, booking(petId, vet.getId(), "09:00"))
                .andExpect(status().is2xxSuccessful());
        String range = "?from=" + date + "&to=" + date.plusDays(1);

        get("/api/v1/appointments" + range, ownerToken).andExpect(jsonPath("$..pet_name", hasItem("Барсик")));
        get("/api/v1/appointments" + range, vetToken).andExpect(jsonPath("$..pet_name", hasItem("Барсик")));
        get("/api/v1/appointments" + range, adminToken).andExpect(jsonPath("$..pet_name", hasItem("Барсик")));
        get("/api/v1/appointments" + range, strangerToken).andExpect(jsonPath("$..pet_name", hasSize(0)));
        get("/api/v1/appointments" + range, otherVetToken).andExpect(jsonPath("$..pet_name", hasSize(0)));
    }
}