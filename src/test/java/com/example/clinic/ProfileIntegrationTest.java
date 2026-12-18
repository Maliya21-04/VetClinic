package com.example.clinic;

import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProfileIntegrationTest extends IntegrationTestBase {

    private AppUser user;
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        user = createUser("profile", Role.USER);
        token = tokenFor(user);
    }

    @Test
    void userSeesOwnProfile() throws Exception {
        get("/api/v1/profile", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value(user.getLogin()));
    }

    @Test
    void userUpdatesProfile() throws Exception {
        put("/api/v1/profile", token, json("name", "Мария", "surname", "Орлова",
                "email", "maria_" + user.getLogin() + "@mail.test"))
                .andExpect(status().is2xxSuccessful());

        get("/api/v1/profile", token).andExpect(jsonPath("$.name").value("Мария"));
    }

    @Test
    void invalidEmailIsRejected() throws Exception {
        put("/api/v1/profile", token, json("name", "Мария", "surname", "Орлова", "email", "not-an-email"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void emailOfAnotherUserIsRejected() throws Exception {
        AppUser other = createUser("other", Role.USER);

        put("/api/v1/profile", token, json("name", "Мария", "surname", "Орлова", "email", other.getEmail()))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void profileRequiresToken() throws Exception {
        get("/api/v1/profile", null).andExpect(status().is4xxClientError());
    }
    private String fullProfile(String email) {
        return json("name", "Мария", "surname", "Орлова", "email", email,
                "phone", "+79990001122", "birth_date", "1995-05-20", "gender", "FEMALE");
    }

    @Test
    void emailOfAnotherUserIsConflict() throws Exception {
        AppUser other = createUser("other", Role.USER);

        put("/api/v1/profile", token, fullProfile(other.getEmail())).andExpect(status().isConflict());
    }

    @Test
    void sameEmailInDifferentCaseIsAllowed() throws Exception {
        put("/api/v1/profile", token, fullProfile(user.getEmail().toUpperCase()))
                .andExpect(status().is2xxSuccessful());
    }

}