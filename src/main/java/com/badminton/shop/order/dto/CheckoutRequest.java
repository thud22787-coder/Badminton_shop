package com.badminton.shop.order.dto;

import com.badminton.shop.payment.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Khớp docs/API.md § POST /orders. */
public record CheckoutRequest(
        @NotNull(message = "addressId không được để trống")
        Long addressId,

        @NotNull(message = "paymentMethod không được để trống")
        PaymentMethod paymentMethod,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String note
) {
}
