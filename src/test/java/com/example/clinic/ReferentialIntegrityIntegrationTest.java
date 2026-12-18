package com.example.clinic;

import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Role;
import com.example.clinic.repository.PetRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional(propagation = Propagation.NOT_SUPPORTED)
class ReferentialIntegrityIntegrationTest extends IntegrationTestBase {

    @Autowired private PetRepository petRepository;

    private AppUser admin;
    private AppUser root;
    private AppUser owner;
    private long petId;
    private String adminToken;
    private String rootToken;

    @BeforeEach
    void setUp() throws Exception {
        admin = createUser("fkadmin", Role.ADMIN);
        root = createUser("fkroot", Role.SUPERADMIN);
        owner = createUser("fkowner", Role.USER);
        adminToken = tokenFor(admin);
        rootToken = tokenFor(root);
        petId = idOf(post("/api/v1/pets", adminToken,
                json("name", "Связанный", "species", "Кошка", "gender", "MALE", "owner_id", owner.getId())));
    }

    @AfterEach
    void cleanUp() {
        petRepository.deleteById(petId);
        userRepository.deleteAll(List.of(admin, root, owner));
    }

    @Test
    void clientWithPetCannotBeDeleted() throws Exception {
        delete("/api/v1/clients/" + owner.getId(), adminToken)
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("связанные данные")));
    }

    @Test
    void userWithPetCannotBeDeleted() throws Exception {
        delete("/api/v1/users/" + owner.getId(), rootToken)
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("связанные данные")));
    }
}