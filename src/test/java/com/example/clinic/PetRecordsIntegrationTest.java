package com.example.clinic;

import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PetRecordsIntegrationTest extends IntegrationTestBase {

    private String vetToken;
    private String ownerToken;
    private String strangerToken;
    private String adminToken;
    private AppUser owner;
    private long petId;

    @BeforeEach
    void setUp() throws Exception {
        vetToken = tokenFor(createUser("vet", Role.VET));
        owner = createUser("owner", Role.USER);
        ownerToken = tokenFor(owner);
        strangerToken = tokenFor(createUser("stranger", Role.USER));
        adminToken = tokenFor(createUser("admin", Role.ADMIN));
        petId = idOf(post("/api/v1/pets", ownerToken,
                json("name", "Барсик", "species", "Кошка", "gender", "MALE")));
    }

    private String record() {
        return json("conclusion", "Здоров", "recommendations", "Витамины");
    }

    @Test
    void vetAddsRecordAndOwnerReadsIt() throws Exception {
        post("/api/v1/pets/" + petId + "/records", vetToken, record()).andExpect(status().is2xxSuccessful());

        get("/api/v1/pets/" + petId + "/records", ownerToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..conclusion", hasItem("Здоров")));
        get("/api/v1/pets/" + petId + "/records?sortBy=date&direction=asc", vetToken)
                .andExpect(status().isOk());
    }

    @Test
    void onlyVetCanAddRecords() throws Exception {
        post("/api/v1/pets/" + petId + "/records", ownerToken, record()).andExpect(status().isForbidden());
        post("/api/v1/pets/" + petId + "/records", adminToken, record()).andExpect(status().isForbidden());
    }

    @Test
    void blankConclusionIsRejected() throws Exception {
        post("/api/v1/pets/" + petId + "/records", vetToken, json("conclusion", ""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void futureVisitDateIsRejected() throws Exception {
        post("/api/v1/pets/" + petId + "/records", vetToken,
                json("conclusion", "Здоров", "visit_date", LocalDate.now().plusDays(1).toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void strangerCannotReadForeignRecords() throws Exception {
        get("/api/v1/pets/" + petId + "/records", strangerToken).andExpect(status().isNotFound());
    }

    @Test
    void recordsOfMissingPetReturn404() throws Exception {
        get("/api/v1/pets/999999/records", vetToken).andExpect(status().isNotFound());
    }

    @Test
    void vetAndAdminSeeAllPetsWithSearchAndSorting() throws Exception {
        get("/api/v1/pets?search=Барс&sortBy=name&direction=desc", vetToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(1));
        get("/api/v1/pets?search=" + owner.getSurname() + "&sortBy=owner", adminToken)
                .andExpect(status().isOk());
        get("/api/v1/pets?sortBy=birthDate&direction=asc", adminToken).andExpect(status().isOk());
        get("/api/v1/pets?sortBy=hack", adminToken).andExpect(status().isOk());
    }

    @Test
    void adminUpdatesPetAndMovesItToAnotherOwner() throws Exception {
        AppUser newOwner = createUser("newowner", Role.USER);

        put("/api/v1/pets/" + petId, adminToken,
                json("name", "Барсик", "species", "Кошка", "gender", "FEMALE", "owner_id", newOwner.getId()))
                .andExpect(status().is2xxSuccessful());

        get("/api/v1/pets", ownerToken).andExpect(jsonPath("$.totalCount").value(0));
    }

    @Test
    void adminCannotCreatePetWithoutOwner() throws Exception {
        post("/api/v1/pets", adminToken, json("name", "Рекс", "species", "Собака"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void updatingAndDeletingMissingPetReturns404() throws Exception {
        put("/api/v1/pets/999999", ownerToken, json("name", "Х", "species", "Кошка"))
                .andExpect(status().isNotFound());
        delete("/api/v1/pets/999999", ownerToken).andExpect(status().isNotFound());
    }

    @Test
    void futureBirthDateIsRejected() throws Exception {
        post("/api/v1/pets", ownerToken, json("name", "Рекс", "species", "Собака",
                "birth_date", LocalDate.now().plusDays(5).toString()))
                .andExpect(status().isBadRequest());
    }
}