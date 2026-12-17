package com.example.clinic.service;

import com.example.clinic.dto.ClientRequest;
import com.example.clinic.dto.ClientUpdateRequest;
import com.example.clinic.dto.DirectoryResponse;
import com.example.clinic.dto.UserRequest;
import com.example.clinic.entity.AppUser;
import com.example.clinic.entity.Role;
import com.example.clinic.repository.AppUserRepository;
import com.example.clinic.repository.DirectoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DirectoryService {

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "name", "surname", "login", "login", "email", "email",
            "phone", "phone", "birthDate", "birthDate");

    private final DirectoryRepository directoryRepository;
    private final AppUserRepository userRepository;
    private final UserService userService;

    @Transactional(readOnly = true)
    public List<DirectoryResponse> list(String login, String role, String search, String sortBy, String direction) {
        boolean staff = isStaff(login);
        if (!staff && !"VET".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Недостаточно прав для этого действия");
        }
        String field = SORT_FIELDS.getOrDefault(sortBy, "surname");
        Sort.Direction dir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Sort sort = Sort.by(dir, field).and(Sort.by("id"));
        String q = "%" + (search == null ? "" : search.trim().toLowerCase()) + "%";
        return directoryRepository.searchByRole(role, q, sort).stream()
                .map(u -> staff ? toResponse(u)
                        : new DirectoryResponse(u.getId(), u.getName(), u.getSurname(), null, null, null, null))
                .toList();
    }

    private boolean isStaff(String login) {
        AppUser me = userRepository.findByLogin(login)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Необходимо войти в систему"));
        String role = String.valueOf(me.getRole());
        return "ADMIN".equals(role) || "SUPERADMIN".equals(role);
    }

    @Transactional
    public DirectoryResponse createClient(String login, ClientRequest r) {
        requireStaff(login);
        UserRequest ur = new UserRequest();
        ur.setLogin(r.login().trim());
        ur.setPassword(r.password());
        ur.setName(r.name().trim());
        ur.setSurname(r.surname().trim());
        ur.setPhone(blankToNull(r.phone()));
        ur.setEmail(blankToNull(r.email()));
        ur.setRole(Role.USER);
        userService.create(ur);
        AppUser created = userRepository.findByLogin(r.login().trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Не удалось создать клиента"));
        return toResponse(created);
    }

    @Transactional
    public DirectoryResponse updateClient(String login, Long id, ClientUpdateRequest r) {
        requireStaff(login);
        AppUser u = findClient(id);
        String email = blankToNull(r.email());
        String old = u.getEmail() == null ? "" : u.getEmail();
        if (email != null && !email.equalsIgnoreCase(old) && userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Такая почта уже используется");
        }
        u.setName(r.name().trim());
        u.setSurname(r.surname().trim());
        u.setPhone(blankToNull(r.phone()));
        u.setEmail(email);
        return toResponse(userRepository.save(u));
    }

    @Transactional
    public void deleteClient(String login, Long id) {
        requireStaff(login);
        AppUser u = findClient(id);
        userRepository.delete(u);
        userRepository.flush();
    }

    private void requireStaff(String login) {
        AppUser me = userRepository.findByLogin(login)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Необходимо войти в систему"));
        String role = String.valueOf(me.getRole());
        if (!"ADMIN".equals(role) && !"SUPERADMIN".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Недостаточно прав для этого действия");
        }
    }

    private AppUser findClient(Long id) {
        AppUser u = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Клиент не найден"));
        if (!"USER".equals(String.valueOf(u.getRole()))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Клиент не найден");
        }
        return u;
    }

    private String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private DirectoryResponse toResponse(AppUser u) {
        return new DirectoryResponse(u.getId(), u.getName(), u.getSurname(), u.getLogin(),
                u.getEmail(), u.getPhone(), u.getBirthDate());
    }
}