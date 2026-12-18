package com.example.clinic;

import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Role;
import com.example.clinic.repository.AppUserRepository;
import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public abstract class IntegrationTestBase {

    protected static final String PASSWORD = "Password123";

    @Autowired protected MockMvc mvc;
    @Autowired protected AppUserRepository userRepository;
    @Autowired protected PasswordEncoder passwordEncoder;

    protected AppUser createUser(String prefix, Role role) {
        AppUser u = new AppUser();
        u.setLogin(prefix + "_" + UUID.randomUUID().toString().substring(0, 8));
        u.setPassword(passwordEncoder.encode(PASSWORD));
        u.setName("Тест");
        u.setSurname(prefix);
        u.setEmail(u.getLogin() + "@mail.test");
        u.setRole(role);
        return userRepository.save(u);
    }

    protected String tokenFor(AppUser user) throws Exception {
        String body = mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("login", user.getLogin(), "password", PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(body, "$.token");
    }

    protected ResultActions get(String url, String token) throws Exception {
        return send(MockMvcRequestBuilders.get(url), token, null);
    }

    protected ResultActions post(String url, String token, String body) throws Exception {
        return send(MockMvcRequestBuilders.post(url), token, body);
    }

    protected ResultActions put(String url, String token, String body) throws Exception {
        return send(MockMvcRequestBuilders.put(url), token, body);
    }

    protected ResultActions patch(String url, String token, String body) throws Exception {
        return send(MockMvcRequestBuilders.patch(url), token, body);
    }

    protected ResultActions delete(String url, String token) throws Exception {
        return send(MockMvcRequestBuilders.delete(url), token, null);
    }

    private ResultActions send(MockHttpServletRequestBuilder builder, String token, String body)
            throws Exception {
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (body != null) builder.contentType(MediaType.APPLICATION_JSON).content(body);
        return mvc.perform(builder);
    }

    protected long idOf(ResultActions result) throws Exception {
        String body = result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    protected static String json(Object... pairs) {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < pairs.length; i += 2) {
            if (i > 0) sb.append(',');
            sb.append('"').append(pairs[i]).append("\":");
            Object v = pairs[i + 1];
            if (v instanceof Number || v instanceof Boolean || v instanceof List) sb.append(v);
            else sb.append('"').append(v).append('"');
        }
        return sb.append('}').toString();
    }
}