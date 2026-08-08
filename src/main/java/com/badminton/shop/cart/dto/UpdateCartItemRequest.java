package com.badminton.shop.cart.dto;

import jakarta.validation.constraints.Min;

/** quantity = 0 nghĩa là xóa dòng (khớp docs/API.md § PUT /cart/items/{itemId}). */
public record UpdateCartItemRequest(
        @Min(value = 0, message = "Số lượng không được âm")
        int quantity
) {
}
