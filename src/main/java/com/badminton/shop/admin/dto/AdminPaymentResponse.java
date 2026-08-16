package com.badminton.shop.admin.dto;

import com.badminton.shop.payment.entity.Payment;
import com.badminton.shop.payment.entity.PaymentMethod;
import com.badminton.shop.payment.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

/** 1 đơn có thể nhiều payment attempt (ADR-008) nên admin xem được cả danh sách. */
public record AdminPaymentResponse(
        Long id,
        PaymentMethod method,
        PaymentStatus status,
        BigDecimal amount,
        String transactionId,
        Instant paidAt,
        Instant createdAt
) {
    public static AdminPaymentResponse from(Payment payment) {
        return new AdminPaymentResponse(
                payment.getId(), payment.getMethod(), payment.getStatus(), payment.getAmount(),
                payment.getTransactionId(), payment.getPaidAt(), payment.getCreatedAt());
    }
}
