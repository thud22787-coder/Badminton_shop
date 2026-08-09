package com.badminton.shop.admin.dto;

import com.badminton.shop.order.dto.OrderItemResponse;
import com.badminton.shop.order.dto.ShippingAddressResponse;
import com.badminton.shop.order.entity.Order;
import com.badminton.shop.order.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Khớp docs/API.md § 9.1 GET /admin/orders/{orderCode} — thêm thông tin khách + mọi payment. */
public record AdminOrderDetailResponse(
        Long id,
        String orderCode,
        OrderStatus status,
        Long customerId,
        String customerEmail,
        String customerName,
        BigDecimal subtotalAmount,
        BigDecimal shippingFee,
        BigDecimal totalAmount,
        String note,
        List<OrderItemResponse> items,
        ShippingAddressResponse shippingAddress,
        List<AdminPaymentResponse> payments,
        Instant createdAt,
        Instant updatedAt
) {
    public static AdminOrderDetailResponse from(Order order) {
        return new AdminOrderDetailResponse(
                order.getId(),
                order.getOrderCode(),
                order.getStatus(),
                order.getUser().getId(),
                order.getUser().getEmail(),
                order.getUser().getFullName(),
                order.getSubtotalAmount(),
                order.getShippingFee(),
                order.getTotalAmount(),
                order.getNote(),
                order.getItems().stream().map(OrderItemResponse::from).toList(),
                ShippingAddressResponse.from(order.getShippingAddress()),
                order.getPayments().stream().map(AdminPaymentResponse::from).toList(),
                order.getCreatedAt(),
                order.getUpdatedAt());
    }
}
