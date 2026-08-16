package com.badminton.shop.order.dto;

import com.badminton.shop.order.entity.Order;
import com.badminton.shop.order.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;

/** Khớp docs/API.md § GET /orders (mỗi phần tử trong content[] — bản tóm tắt). */
public record OrderSummaryResponse(
        Long id,
        String orderCode,
        OrderStatus status,
        BigDecimal totalAmount,
        int itemCount,
        Instant createdAt
) {
    public static OrderSummaryResponse from(Order order) {
        return new OrderSummaryResponse(
                order.getId(), order.getOrderCode(), order.getStatus(),
                order.getTotalAmount(), order.getItems().size(), order.getCreatedAt());
    }
}
