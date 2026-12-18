package com.example.clinic;

import com.example.clinic.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ErrorHandlingIntegrationTest extends IntegrationTestBase {

    private void login(String login, String password, int expected) throws Exception {
        mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("login", login, "password", password)))
                .andExpect(status().is(expected));
    }

    @Test
    void unknownLoginReturns401() throws Exception {
        login("nobody_" + System.nanoTime(), PASSWORD, 401);
    }

    @Test
    void registrationRejectsInvalidData() throws Exception {
        mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("login", "ab", "password", "1", "name", "", "surname", "",
                                "email", "bad")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedJsonIsClientError() throws Exception {
        String token = tokenFor(createUser("json", Role.USER));

        mvc.perform(MockMvcRequestBuilders.post("/api/v1/pets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{broken"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void errorBodyContainsMessage() throws Exception {
        String token = tokenFor(createUser("msg", Role.USER));

        put("/api/v1/pets/999999", token, json("name", "Х", "species", "Кошка"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void unknownApiPathIsClientError() throws Exception {
        String token = tokenFor(createUser("path", Role.USER));

        get("/api/v1/does-not-exist", token).andExpect(status().is4xxClientError());
    }

    @Test
    void unsupportedMethodIsClientError() throws Exception {
        String token = tokenFor(createUser("method", Role.USER));

        patch("/api/v1/pets", token, json("name", "Х")).andExpect(status().is4xxClientError());
    }
}