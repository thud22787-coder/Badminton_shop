package com.badminton.shop.admin.dto;

import com.badminton.shop.order.entity.Order;
import com.badminton.shop.order.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;

/** Khớp docs/API.md § 9.1 GET /admin/orders. */
public record AdminOrderSummaryResponse(
        Long id,
        String orderCode,
        OrderStatus status,
        String customerEmail,
        String customerName,
        BigDecimal totalAmount,
        int itemCount,
        Instant createdAt
) {
    public static AdminOrderSummaryResponse from(Order order) {
        return new AdminOrderSummaryResponse(
                order.getId(),
                order.getOrderCode(),
                order.getStatus(),
                order.getUser().getEmail(),
                order.getUser().getFullName(),
                order.getTotalAmount(),
                order.getItems().size(),
                order.getCreatedAt());
    }
}
