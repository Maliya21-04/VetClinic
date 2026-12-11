package com.example.clinic.mapper;

import com.example.clinic.dto.*;
import com.example.clinic.entity.AppUser;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class UserMapperImpl implements UserMapper {

    @Override
    public UserResponse toResponse(AppUser u) {
        return new UserResponse(u.getId(), u.getLogin(), u.getEmail(), u.getName(),
                u.getSurname(), u.getBirthDate(), u.getGender(), u.getPhone(),
                u.getRole(), u.getCreatedAt());
    }

    @Override
    public AppUser toEntity(UserRequest r) {
        AppUser u = new AppUser();
        u.setLogin(r.getLogin());
        u.setEmail(r.getEmail());
        u.setName(r.getName());
        u.setSurname(r.getSurname());
        u.setBirthDate(r.getBirthDate());
        u.setGender(r.getGender());
        u.setPhone(r.getPhone());
        u.setRole(r.getRole());
        return u;
    }

    @Override
    public void updateEntity(AppUser u, UserUpdateRequest r) {
        u.setEmail(r.getEmail());
        u.setName(r.getName());
        u.setSurname(r.getSurname());
        u.setBirthDate(r.getBirthDate());
        u.setGender(r.getGender());
        u.setPhone(r.getPhone());
    }

    @Override
    public List<UserResponse> toResponseList(List<AppUser> users) {
        return users.stream().map(this::toResponse).toList();
    }

    @Override
    public UserResponseList toListResponse(List<AppUser> users) {
        List<UserResponse> list = toResponseList(users);
        return new UserResponseList(list, list.size());
    }
}
