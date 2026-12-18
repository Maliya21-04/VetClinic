package com.example.clinic;

import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.UUID;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.lessThan;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BoundaryCasesIntegrationTest extends IntegrationTestBase {

    private AppUser admin;
    private AppUser vet;
    private AppUser owner;
    private AppUser stranger;
    private String rootToken;
    private String adminToken;
    private String vetToken;
    private String ownerToken;
    private long petId;

    @BeforeEach
    void setUp() throws Exception {
        rootToken = tokenFor(createUser("root", Role.SUPERADMIN));
        admin = createUser("admin", Role.ADMIN);
        adminToken = tokenFor(admin);
        vet = createUser("vet", Role.VET);
        vetToken = tokenFor(vet);
        owner = createUser("owner", Role.USER);
        ownerToken = tokenFor(owner);
        stranger = createUser("stranger", Role.USER);
        petId = idOf(post("/api/v1/pets", ownerToken,
                json("name", "Барсик", "species", "Кошка", "gender", "MALE")));
    }

    private String registration(String login, String email) {
        return json("login", login, "password", PASSWORD, "name", "Анна", "surname", "Иванова", "email", email);
    }

    private void expectFailure(org.springframework.test.web.servlet.ResultActions result) throws Exception {
        result.andExpect(status().is(greaterThanOrEqualTo(400)));
    }

    @Test
    void registrationWithUsedEmailIsRejected() throws Exception {
        mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registration("fresh_" + UUID.randomUUID().toString().substring(0, 8), owner.getEmail())))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void clientWithUsedEmailIsRejected() throws Exception {
        post("/api/v1/clients", adminToken, json("login", "cl_" + UUID.randomUUID().toString().substring(0, 8),
                "password", PASSWORD, "name", "Мария", "surname", "Сидорова", "email", owner.getEmail()))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void clientCanKeepOwnEmailButNotTakeForeignOne() throws Exception {
        put("/api/v1/clients/" + owner.getId(), adminToken,
                json("name", "Новое", "surname", "Имя", "email", owner.getEmail()))
                .andExpect(status().is2xxSuccessful());
        put("/api/v1/clients/" + owner.getId(), adminToken,
                json("name", "Новое", "surname", "Имя", "email", stranger.getEmail()))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void unknownRoleInPatchIsRejected() throws Exception {
        patch("/api/v1/users/" + stranger.getId() + "/role", rootToken, json("role", "NOPE"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void roleChangeToSuperadminDoesNotCrash() throws Exception {
        patch("/api/v1/users/" + stranger.getId() + "/role", rootToken, json("role", "SUPERADMIN"))
                .andExpect(status().is(lessThan(500)));
    }

    @Test
    void searchWithoutMatchesReturnsEmptyLists() throws Exception {
        for (String url : new String[]{"/api/v1/pets?search=zzzzqq", "/api/v1/clients?search=zzzzqq",
                "/api/v1/doctors?search=zzzzqq"}) {
            get(url, adminToken).andExpect(status().isOk()).andExpect(jsonPath("$.totalCount").value(0));
        }
        get("/api/v1/users?search=zzzzqq", rootToken).andExpect(jsonPath("$.totalCount").value(0));
        get("/api/v1/pets?search=zzzzqq", ownerToken).andExpect(jsonPath("$.totalCount").value(0));
        get("/api/v1/pets?search=zzzzqq", vetToken).andExpect(jsonPath("$.totalCount").value(0));
    }

    @Test
    void blankSearchAndUnknownDirectionAreTolerated() throws Exception {
        get("/api/v1/clients?search=%20%20&direction=up", adminToken).andExpect(status().isOk());
        get("/api/v1/pets?search=&direction=up", ownerToken).andExpect(status().isOk());
        get("/api/v1/users?direction=sideways", rootToken).andExpect(status().isOk());
    }

    @Test
    void vetCannotCreateOrDeletePets() throws Exception {
        post("/api/v1/pets", vetToken, json("name", "Рекс", "species", "Собака"))
                .andExpect(status().is4xxClientError());
        delete("/api/v1/pets/" + petId, vetToken).andExpect(status().is4xxClientError());
    }

    @Test
    void userCannotCreatePetForAnotherOwner() throws Exception {
        post("/api/v1/pets", ownerToken,
                json("name", "Рекс", "species", "Собака", "owner_id", stranger.getId()))
                .andExpect(status().is2xxSuccessful());

        get("/api/v1/pets", tokenFor(stranger)).andExpect(jsonPath("$.totalCount").value(0));
    }

    @Test
    void adminPetWithMissingOrForeignRoleOwner() throws Exception {
        post("/api/v1/pets", adminToken, json("name", "Рекс", "species", "Собака", "owner_id", 999999))
                .andExpect(status().isNotFound());
        post("/api/v1/pets", adminToken, json("name", "Рекс", "species", "Собака", "owner_id", vet.getId()))
                .andExpect(status().is(lessThan(500)));
    }

    @Test
    void invalidGenderDoesNotCrash() throws Exception {
        post("/api/v1/pets", ownerToken, json("name", "Рекс", "species", "Собака", "gender", "ROBOT"))
                .andExpect(status().is(lessThan(500)));
    }

    @Test
    void malformedRequestsGetClientErrors() throws Exception {
        expectFailure(get("/api/v1/pets/abc/records", vetToken));
        expectFailure(get("/api/v1/schedule/slots", ownerToken));
        expectFailure(get("/api/v1/schedule/slots?doctor_id=" + vet.getId() + "&date=not-a-date", ownerToken));
        expectFailure(get("/api/v1/appointments?from=bad&to=worse", ownerToken));
        expectFailure(mvc.perform(MockMvcRequestBuilders.post("/api/v1/pets")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.TEXT_PLAIN).content("just text")));
        expectFailure(mvc.perform(MockMvcRequestBuilders.post("/api/v1/pets")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)));
    }

    @Test
    void appointmentsWithoutRangeDoNotCrash() throws Exception {
        get("/api/v1/appointments", ownerToken).andExpect(status().is(lessThan(500)));
    }
}