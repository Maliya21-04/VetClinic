package com.example.clinic;

import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PetIntegrationTest extends IntegrationTestBase {

    private AppUser owner;
    private String ownerToken;
    private String strangerToken;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        owner = createUser("owner", Role.USER);
        ownerToken = tokenFor(owner);
        strangerToken = tokenFor(createUser("stranger", Role.USER));
        adminToken = tokenFor(createUser("admin", Role.ADMIN));
    }

    private String petBody(String name) {
        return json("name", name, "species", "Кошка", "breed", "Мейн-кун", "gender", "MALE");
    }

    @Test
    void ownerCreatesAndSeesOwnPet() throws Exception {
        post("/api/v1/pets", ownerToken, petBody("Барсик")).andExpect(status().is2xxSuccessful());

        get("/api/v1/pets", ownerToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(1))
                .andExpect(jsonPath("$.response[0].name").value("Барсик"));
    }

    @Test
    void strangerDoesNotSeeForeignPet() throws Exception {
        post("/api/v1/pets", ownerToken, petBody("Барсик")).andExpect(status().is2xxSuccessful());

        get("/api/v1/pets", strangerToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(0));
    }

    @Test
    void strangerCannotUpdateForeignPet() throws Exception {
        long id = idOf(post("/api/v1/pets", ownerToken, petBody("Барсик")));

        put("/api/v1/pets/" + id, strangerToken, petBody("Чужой")).andExpect(status().isNotFound());
    }

    @Test
    void ownerUpdatesPet() throws Exception {
        long id = idOf(post("/api/v1/pets", ownerToken, petBody("Барсик")));

        put("/api/v1/pets/" + id, ownerToken, petBody("Мурзик")).andExpect(status().is2xxSuccessful());

        get("/api/v1/pets", ownerToken).andExpect(jsonPath("$.response[0].name").value("Мурзик"));
    }

    @Test
    void ownerDeletesPet() throws Exception {
        long id = idOf(post("/api/v1/pets", ownerToken, petBody("Барсик")));

        delete("/api/v1/pets/" + id, ownerToken).andExpect(status().is2xxSuccessful());

        get("/api/v1/pets", ownerToken).andExpect(jsonPath("$.totalCount").value(0));
    }

    @Test
    void adminCreatesPetForOwner() throws Exception {
        String body = json("name", "Рекс", "species", "Собака", "gender", "MALE", "owner_id", owner.getId());

        post("/api/v1/pets", adminToken, body).andExpect(status().is2xxSuccessful());

        get("/api/v1/pets", ownerToken).andExpect(jsonPath("$.response[0].name").value("Рекс"));
    }

    @Test
    void blankNameIsRejected() throws Exception {
        post("/api/v1/pets", ownerToken, json("name", "", "species", "Кошка"))
                .andExpect(status().isBadRequest());
    }
}