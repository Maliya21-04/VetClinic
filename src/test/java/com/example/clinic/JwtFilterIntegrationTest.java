package com.example.clinic;

import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import static org.hamcrest.Matchers.lessThan;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class JwtFilterIntegrationTest extends IntegrationTestBase {

    private void expectClosed(String header) throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/pets").header("Authorization", header))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void garbageTokenIsRejected() throws Exception {
        expectClosed("Bearer not.a.token");
    }

    @Test
    void emptyBearerIsRejected() throws Exception {
        expectClosed("Bearer ");
    }

    @Test
    void otherAuthSchemeIsRejected() throws Exception {
        expectClosed("Basic dXNlcjpwYXNz");
    }

    @Test
    void tamperedTokenIsRejected() throws Exception {
        String token = tokenFor(createUser("tamper", Role.USER));
        int pos = token.indexOf('.') + 5;
        String bad = token.substring(0, pos) + (token.charAt(pos) == 'A' ? 'B' : 'A') + token.substring(pos + 1);

        expectClosed("Bearer " + bad);
    }

    @Test
    void tokenOfDeletedUserIsRejected() throws Exception {
        AppUser user = createUser("gone", Role.USER);
        String token = tokenFor(user);
        userRepository.delete(user);
        userRepository.flush();

        expectClosed("Bearer " + token);
    }

    @Test
    void badTokenDoesNotBreakPublicPages() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/login.html").header("Authorization", "Bearer not.a.token"))
                .andExpect(status().is(lessThan(500)));
    }

    @Test
    void validTokenOpensProtectedEndpoint() throws Exception {
        String token = tokenFor(createUser("fine", Role.USER));

        get("/api/v1/pets", token).andExpect(status().isOk());
    }
}