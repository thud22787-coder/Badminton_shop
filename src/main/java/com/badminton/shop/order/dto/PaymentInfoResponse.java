package com.badminton.shop.order.dto;

import com.badminton.shop.payment.entity.Payment;
import com.badminton.shop.payment.entity.PaymentMethod;
import com.badminton.shop.payment.entity.PaymentStatus;

/** Khớp docs/API.md § POST /orders (field "payment"). paymentUrl null nếu là COD. */
public record PaymentInfoResponse(
        PaymentMethod method,
        PaymentStatus status,
        String paymentUrl
) {
    public static PaymentInfoResponse of(Payment payment, String paymentUrl) {
        return new PaymentInfoResponse(payment.getMethod(), payment.getStatus(), paymentUrl);
    }
}
