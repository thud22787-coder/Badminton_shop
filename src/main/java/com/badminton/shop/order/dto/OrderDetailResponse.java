package com.badminton.shop.order.dto;

import com.badminton.shop.order.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Khớp docs/API.md § POST /orders và GET /orders/{orderCode}. */
public record OrderDetailResponse(
        Long id,
        String orderCode,
        OrderStatus status,
        BigDecimal subtotalAmount,
        BigDecimal shippingFee,
        BigDecimal totalAmount,
        List<OrderItemResponse> items,
        ShippingAddressResponse shippingAddress,
        PaymentInfoResponse payment,
        Instant createdAt
) {
}
