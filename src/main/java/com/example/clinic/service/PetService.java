package com.example.clinic.service;

import com.example.clinic.dto.PetRequest;
import com.example.clinic.dto.PetResponse;
import com.example.clinic.dto.RecordRequest;
import com.example.clinic.dto.RecordResponse;
import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.MedicalRecord;
import com.example.clinic.entity.Pet;
import com.example.clinic.repository.AppUserRepository;
import com.example.clinic.repository.MedicalRecordRepository;
import com.example.clinic.repository.PetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PetService {

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "name", "name", "species", "species", "breed", "breed",
            "birthDate", "birthDate", "owner", "owner.surname");

    private final PetRepository petRepository;
    private final MedicalRecordRepository recordRepository;
    private final AppUserRepository userRepository;

    @Transactional(readOnly = true)
    public List<PetResponse> list(String login, String search, String sortBy, String direction) {
        AppUser me = currentUser(login);
        String field = SORT_FIELDS.getOrDefault(sortBy, "name");
        Sort.Direction dir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Sort sort = Sort.by(dir, field).and(Sort.by("id"));
        String q = "%" + (search == null ? "" : search.trim().toLowerCase()) + "%";

        List<Pet> found = hasRole(me, "USER")
                ? petRepository.searchByOwner(me.getId(), q, sort)
                : petRepository.searchAll(q, sort);
        return found.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<RecordResponse> records(String login, Long petId, String direction) {
        AppUser me = currentUser(login);
        loadAccessiblePet(me, petId);
        Sort.Direction dir = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = Sort.by(dir, "recordDate").and(Sort.by(dir, "id"));
        return recordRepository.findByPetId(petId, sort).stream().map(this::toResponse).toList();
    }

    @Transactional
    public RecordResponse addRecord(String login, Long petId, RecordRequest r) {
        AppUser me = currentUser(login);
        if (!hasRole(me, "VET")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Записи в медицинскую карту вносит только врач");
        }
        Pet pet = loadAccessiblePet(me, petId);

        LocalDate date = r.visitDate() == null ? LocalDate.now() : r.visitDate();
        if (date.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Дата приема не может быть в будущем");
        }

        MedicalRecord rec = new MedicalRecord();
        rec.setPet(pet);
        rec.setDoctor(me);
        rec.setRecordDate(date);
        rec.setConclusion(r.conclusion().trim());
        String text = r.recommendations();
        rec.setRecommendations(text == null || text.isBlank() ? null : text.trim());
        return toResponse(recordRepository.save(rec));
    }

    private AppUser currentUser(String login) {
        return userRepository.findByLogin(login)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Необходимо войти в систему"));
    }

    private boolean hasRole(AppUser u, String role) {
        return role.equals(String.valueOf(u.getRole()));
    }

    private Pet loadAccessiblePet(AppUser me, Long petId) {
        Pet pet = petRepository.findById(petId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Питомец не найден"));
        if (hasRole(me, "USER") && !pet.getOwner().getId().equals(me.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Питомец не найден");
        }
        return pet;
    }

    private PetResponse toResponse(Pet p) {
        AppUser o = p.getOwner();
        return new PetResponse(p.getId(), p.getName(), p.getSpecies(), p.getBreed(), p.getBirthDate(),
                p.getGender(), o.getId(), o.getName() + " " + o.getSurname());
    }

    private RecordResponse toResponse(MedicalRecord m) {
        AppUser d = m.getDoctor();
        return new RecordResponse(m.getId(), m.getRecordDate(), m.getConclusion(), m.getRecommendations(),
                d == null ? null : d.getName() + " " + d.getSurname());
    }

    @Transactional
    public PetResponse create(String login, PetRequest r) {
        AppUser me = currentUser(login);
        Pet pet = new Pet();
        pet.setOwner(resolveOwner(me, r.ownerId()));
        apply(pet, r);
        return toResponse(petRepository.save(pet));
    }

    @Transactional
    public PetResponse update(String login, Long id, PetRequest r) {
        AppUser me = currentUser(login);
        ensureCanEdit(me);
        Pet pet = loadAccessiblePet(me, id);
        if (hasRole(me, "ADMIN")) {
            pet.setOwner(resolveOwner(me, r.ownerId()));
        }
        apply(pet, r);
        return toResponse(petRepository.save(pet));
    }

    @Transactional
    public void delete(String login, Long id) {
        AppUser me = currentUser(login);
        ensureCanEdit(me);
        Pet pet = loadAccessiblePet(me, id);
        petRepository.delete(pet);
        petRepository.flush();
    }

    private void ensureCanEdit(AppUser me) {
        if (!hasRole(me, "ADMIN") && !hasRole(me, "USER")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Недостаточно прав для этого действия");
        }
    }

    private AppUser resolveOwner(AppUser me, Long ownerId) {
        if (hasRole(me, "USER")) return me;
        if (!hasRole(me, "ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Недостаточно прав для этого действия");
        }
        if (ownerId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Выберите владельца");
        }
        AppUser owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Владелец не найден"));
        if (!hasRole(owner, "USER")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Владельцем может быть только клиент");
        }
        return owner;
    }

    private void apply(Pet pet, PetRequest r) {
        if (r.birthDate() != null && r.birthDate().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Дата рождения не может быть в будущем");
        }
        pet.setName(r.name().trim());
        pet.setSpecies(r.species().trim());
        pet.setBreed(r.breed() == null || r.breed().isBlank() ? null : r.breed().trim());
        pet.setBirthDate(r.birthDate());
        pet.setGender(r.gender());
    }
}