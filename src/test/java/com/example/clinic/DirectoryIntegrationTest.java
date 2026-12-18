package com.example.clinic;

import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DirectoryIntegrationTest extends IntegrationTestBase {

    private String adminToken;
    private String userToken;
    private String vetToken;
    private AppUser vet;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = tokenFor(createUser("admin", Role.ADMIN));
        userToken = tokenFor(createUser("plain", Role.USER));
        vet = createUser("doctor", Role.VET);
        vetToken = tokenFor(vet);
    }

    private String clientBody(String login) {
        return json("login", login, "password", PASSWORD, "name", "Мария",
                "surname", "Сидорова", "email", login + "@mail.test");
    }

    private String freshLogin() {
        return "cl_" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void adminListsClientsWithSearchAndSorting() throws Exception {
        createUser("buyer", Role.USER);

        get("/api/v1/clients?search=buyer&sortBy=surname&direction=desc", adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(1));
        get("/api/v1/clients?sortBy=unknown", adminToken).andExpect(status().isOk());
    }

    @Test
    void clientsAreClosedForUserAndVet() throws Exception {
        get("/api/v1/clients", userToken).andExpect(status().isForbidden());
        get("/api/v1/clients", vetToken).andExpect(status().isForbidden());
    }

    @Test
    void adminCreatesClient() throws Exception {
        post("/api/v1/clients", adminToken, clientBody(freshLogin())).andExpect(status().is2xxSuccessful());
    }

    @Test
    void duplicateClientLoginIsConflict() throws Exception {
        String login = freshLogin();
        post("/api/v1/clients", adminToken, clientBody(login)).andExpect(status().is2xxSuccessful());

        post("/api/v1/clients", adminToken, clientBody(login)).andExpect(status().isConflict());
    }

    @Test
    void clientWithoutNameIsRejected() throws Exception {
        post("/api/v1/clients", adminToken,
                json("login", freshLogin(), "password", PASSWORD, "name", "", "surname", "Сидорова"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminUpdatesClient() throws Exception {
        AppUser client = createUser("client", Role.USER);

        put("/api/v1/clients/" + client.getId(), adminToken,
                json("name", "Новое", "surname", "Имя", "email", "upd_" + client.getEmail()))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    void updatingMissingClientReturns404() throws Exception {
        put("/api/v1/clients/999999", adminToken, json("name", "А", "surname", "Б"))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminDeletesClient() throws Exception {
        AppUser client = createUser("client", Role.USER);

        delete("/api/v1/clients/" + client.getId(), adminToken).andExpect(status().is2xxSuccessful());
    }

    @Test
    void deletingMissingClientReturns404() throws Exception {
        delete("/api/v1/clients/999999", adminToken).andExpect(status().isNotFound());
    }

    @Test
    void doctorCannotBeDeletedThroughClients() throws Exception {
        delete("/api/v1/clients/" + vet.getId(), adminToken).andExpect(status().is4xxClientError());
    }

    @Test
    void adminSeesFullDoctorData() throws Exception {
        get("/api/v1/doctors?search=doctor&sortBy=surname&direction=asc", adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response[*].login", hasItem(vet.getLogin())));
    }

    @Test
    void userSeesDoctorsWithoutContacts() throws Exception {
        get("/api/v1/doctors", userToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response[0].login").doesNotExist())
                .andExpect(jsonPath("$.response[0].email").doesNotExist());
    }
}