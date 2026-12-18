package com.example.clinic;

import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserAdminIntegrationTest extends IntegrationTestBase {

    private AppUser root;
    private String rootToken;

    @BeforeEach
    void setUp() throws Exception {
        root = createUser("root", Role.SUPERADMIN);
        rootToken = tokenFor(root);
    }

    private String newUser(String login, String password, String role) {
        return json("name", "Иван", "surname", "Петров", "login", login,
                "password", password, "role", role);
    }

    private String freshLogin() {
        return "new_" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void listSupportsSearchAndSorting() throws Exception {
        createUser("zeta", Role.USER);

        get("/api/v1/users?search=zeta&sortBy=surname&direction=desc", rootToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(1));
        get("/api/v1/users?sortBy=login&direction=asc", rootToken).andExpect(status().isOk());
        get("/api/v1/users?sortBy=password", rootToken).andExpect(status().isOk());
    }

    @Test
    void superadminCreatesUser() throws Exception {
        post("/api/v1/users", rootToken, newUser(freshLogin(), PASSWORD, "ADMIN"))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    void duplicateLoginIsConflict() throws Exception {
        String login = freshLogin();
        post("/api/v1/users", rootToken, newUser(login, PASSWORD, "VET")).andExpect(status().is2xxSuccessful());

        post("/api/v1/users", rootToken, newUser(login, PASSWORD, "VET")).andExpect(status().isConflict());
    }

    @Test
    void shortPasswordIsRejected() throws Exception {
        post("/api/v1/users", rootToken, newUser(freshLogin(), "123", "ADMIN"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownRoleIsRejected() throws Exception {
        post("/api/v1/users", rootToken, newUser(freshLogin(), PASSWORD, "NOPE"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void superadminUpdatesUser() throws Exception {
        AppUser target = createUser("target", Role.USER);

        put("/api/v1/users/" + target.getId(), rootToken,
                json("name", "Новое", "surname", "Имя", "role", "VET"))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    void updatingMissingUserReturns404() throws Exception {
        put("/api/v1/users/999999", rootToken, json("name", "А", "surname", "Б", "role", "USER"))
                .andExpect(status().isNotFound());
    }

    @Test
    void superadminChangesRoleOfAnotherUser() throws Exception {
        AppUser target = createUser("target", Role.USER);

        patch("/api/v1/users/" + target.getId() + "/role", rootToken, json("role", "VET"))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    void ownRoleCannotBeChanged() throws Exception {
        patch("/api/v1/users/" + root.getId() + "/role", rootToken, json("role", "ADMIN"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void superadminDeletesAnotherUser() throws Exception {
        AppUser target = createUser("target", Role.USER);

        delete("/api/v1/users/" + target.getId(), rootToken).andExpect(status().is2xxSuccessful());
    }

    @Test
    void ownAccountCannotBeDeleted() throws Exception {
        delete("/api/v1/users/" + root.getId(), rootToken).andExpect(status().isBadRequest());
    }

    @Test
    void deletingMissingUserReturns404() throws Exception {
        delete("/api/v1/users/999999", rootToken).andExpect(status().isNotFound());
    }
}