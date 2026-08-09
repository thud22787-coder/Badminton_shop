package com.badminton.shop.admin.dto;

import com.badminton.shop.user.entity.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(
        @NotNull(message = "role không được để trống")
        Role role
) {
}
