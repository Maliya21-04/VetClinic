package com.example.clinic.controller;

import com.example.clinic.dto.ClientRequest;
import com.example.clinic.dto.ClientUpdateRequest;
import com.example.clinic.dto.DirectoryResponse;
import com.example.clinic.service.DirectoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DirectoryController {

    private final DirectoryService directoryService;

    @GetMapping("/doctors")
    public Map<String, Object> doctors(Authentication auth,
                                       @RequestParam(required = false) String search,
                                       @RequestParam(defaultValue = "name") String sortBy,
                                       @RequestParam(defaultValue = "asc") String direction) {
        return wrap(directoryService.list(auth.getName(), "VET", search, sortBy, direction));
    }

    @GetMapping("/clients")
    public Map<String, Object> clients(Authentication auth,
                                       @RequestParam(required = false) String search,
                                       @RequestParam(defaultValue = "name") String sortBy,
                                       @RequestParam(defaultValue = "asc") String direction) {
        return wrap(directoryService.list(auth.getName(), "USER", search, sortBy, direction));
    }

    @PostMapping("/clients")
    @ResponseStatus(HttpStatus.CREATED)
    public DirectoryResponse createClient(Authentication auth, @Valid @RequestBody ClientRequest request) {
        return directoryService.createClient(auth.getName(), request);
    }

    @PutMapping("/clients/{id}")
    public DirectoryResponse updateClient(Authentication auth, @PathVariable Long id,
                                          @Valid @RequestBody ClientUpdateRequest request) {
        return directoryService.updateClient(auth.getName(), id, request);
    }

    @DeleteMapping("/clients/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteClient(Authentication auth, @PathVariable Long id) {
        directoryService.deleteClient(auth.getName(), id);
    }

    private Map<String, Object> wrap(List<DirectoryResponse> list) {
        return Map.of("response", list, "totalCount", list.size());
    }
}