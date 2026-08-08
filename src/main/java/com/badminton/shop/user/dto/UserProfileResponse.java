package com.badminton.shop.user.dto;

import com.badminton.shop.user.entity.Role;
import com.badminton.shop.user.entity.User;

import java.time.Instant;

/** Khớp docs/API.md § GET /users/me */
public record UserProfileResponse(
        Long id,
        String email,
        String fullName,
        String phone,
        Role role,
        Instant createdAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(), user.getEmail(), user.getFullName(),
                user.getPhone(), user.getRole(), user.getCreatedAt());
    }
}
