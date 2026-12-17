package com.example.clinic.controller;

import com.example.clinic.dto.PetRequest;
import com.example.clinic.dto.PetResponse;
import com.example.clinic.dto.RecordRequest;
import com.example.clinic.dto.RecordResponse;
import com.example.clinic.service.PetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/pets")
@RequiredArgsConstructor
public class PetController {

    private final PetService petService;

    @GetMapping
    public Map<String, Object> list(Authentication auth,
                                    @RequestParam(required = false) String search,
                                    @RequestParam(defaultValue = "name") String sortBy,
                                    @RequestParam(defaultValue = "asc") String direction) {
        List<PetResponse> list = petService.list(auth.getName(), search, sortBy, direction);
        return Map.of("response", list, "totalCount", list.size());
    }

    @GetMapping("/{id}/records")
    public Map<String, Object> records(Authentication auth, @PathVariable Long id,
                                       @RequestParam(defaultValue = "desc") String direction) {
        List<RecordResponse> list = petService.records(auth.getName(), id, direction);
        return Map.of("response", list, "totalCount", list.size());
    }

    @PostMapping("/{id}/records")
    @ResponseStatus(HttpStatus.CREATED)
    public RecordResponse addRecord(Authentication auth, @PathVariable Long id,
                                    @Valid @RequestBody RecordRequest request) {
        return petService.addRecord(auth.getName(), id, request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PetResponse create(Authentication auth, @Valid @RequestBody PetRequest request) {
        return petService.create(auth.getName(), request);
    }

    @PutMapping("/{id}")
    public PetResponse update(Authentication auth, @PathVariable Long id,
                              @Valid @RequestBody PetRequest request) {
        return petService.update(auth.getName(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication auth, @PathVariable Long id) {
        petService.delete(auth.getName(), id);
    }

}