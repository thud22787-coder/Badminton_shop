package com.badminton.shop.admin.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
        @NotNull(message = "active không được để trống")
        Boolean active
) {
}
