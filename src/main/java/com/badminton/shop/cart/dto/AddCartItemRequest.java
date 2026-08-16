package com.badminton.shop.cart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AddCartItemRequest(
        @NotNull(message = "variantId không được để trống")
        Long variantId,

        @Min(value = 1, message = "Số lượng phải lớn hơn 0")
        int quantity
) {
}
