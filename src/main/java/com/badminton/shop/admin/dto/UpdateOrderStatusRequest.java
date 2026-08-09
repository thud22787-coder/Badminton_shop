package com.badminton.shop.admin.dto;

import com.badminton.shop.order.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(
        @NotNull(message = "status không được để trống")
        OrderStatus status
) {
}
