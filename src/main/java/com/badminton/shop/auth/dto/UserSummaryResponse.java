package com.badminton.shop.auth.dto;

import com.badminton.shop.user.entity.Role;
import com.badminton.shop.user.entity.User;

public record UserSummaryResponse(
        Long id,
        String email,
        String fullName,
        Role role
) {
    public static UserSummaryResponse from(User user) {
        return new UserSummaryResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole());
    }
}
