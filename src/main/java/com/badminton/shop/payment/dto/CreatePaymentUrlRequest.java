package com.badminton.shop.payment.dto;

import jakarta.validation.constraints.NotBlank;

/** Khớp docs/API.md § POST /payments/vnpay/create. */
public record CreatePaymentUrlRequest(
        @NotBlank(message = "orderCode không được để trống")
        String orderCode
) {
}
