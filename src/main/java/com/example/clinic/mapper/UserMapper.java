package com.example.clinic.mapper;

import com.example.clinic.dto.*;
import com.example.clinic.entity.AppUser;
import java.util.List;

public interface UserMapper {
    UserResponse toResponse(AppUser user);
    AppUser toEntity(UserRequest request);
    void updateEntity(AppUser user, UserUpdateRequest request);
    List<UserResponse> toResponseList(List<AppUser> users);
    UserResponseList toListResponse(List<AppUser> users);
}
