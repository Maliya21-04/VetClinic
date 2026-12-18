package com.example.clinic;

import com.example.clinic.entity.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.UUID;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends IntegrationTestBase {

    private String registerBody(String login) {
        return json("login", login, "password", PASSWORD, "name", "Анна",
                "surname", "Иванова", "email", login + "@mail.test");
    }

    @Test
    void registrationThenLoginGivesUserRole() throws Exception {
        String login = "reg_" + UUID.randomUUID().toString().substring(0, 8);

        mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(registerBody(login)))
                .andExpect(status().is2xxSuccessful());

        mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("login", login, "password", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void duplicateLoginIsRejected() throws Exception {
        String login = "dup_" + UUID.randomUUID().toString().substring(0, 8);
        for (int i = 0; i < 2; i++) {
            var result = mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/register")
                    .contentType(MediaType.APPLICATION_JSON).content(registerBody(login)));
            if (i == 0) result.andExpect(status().is2xxSuccessful());
            else result.andExpect(status().is4xxClientError());
        }
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        var user = createUser("auth", Role.USER);

        mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("login", user.getLogin(), "password", "WrongPassword1")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointWithoutTokenIsClosed() throws Exception {
        get("/api/v1/pets", null).andExpect(status().is4xxClientError());
    }

    @Test
    void userCannotOpenUsersList() throws Exception {
        String token = tokenFor(createUser("plain", Role.USER));

        get("/api/v1/users", token).andExpect(status().isForbidden());
    }

    @Test
    void superadminCanListUsers() throws Exception {
        String token = tokenFor(createUser("root", Role.SUPERADMIN));

        get("/api/v1/users", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(greaterThanOrEqualTo(1)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/v1/pets", "/api/v1/appointments", "/api/v1/doctors",
            "/api/v1/clients", "/api/v1/users", "/api/v1/profile",
            "/api/v1/schedule/days?doctor_id=1"})
    void everyApiEndpointRequiresToken(String url) throws Exception {
        get(url, null).andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousCannotSetWorkDays() throws Exception {
        post("/api/v1/schedule/work-days", null, json("doctor_id", 1)).andExpect(status().isUnauthorized());
    }
}