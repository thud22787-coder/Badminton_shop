package com.badminton.shop.order.entity;

/**
 * State machine (xem docs/API.md § Phụ lục):
 * PENDING -(thanh toán thành công)-> PAID -> SHIPPING -> DELIVERED -> COMPLETED
 * PENDING -(hủy)-> CANCELLED ; PAID -(hoàn tiền)-> REFUNDED
 */
public enum OrderStatus {
    PENDING,
    PAID,
    SHIPPING,
    DELIVERED,
    COMPLETED,
    CANCELLED,
    REFUNDED
}
