package com.badminton.shop.cart.dto;

import com.badminton.shop.cart.entity.Cart;

import java.math.BigDecimal;
import java.util.List;

/** Khớp docs/API.md § GET /cart. */
public record CartResponse(
        Long id,
        List<CartItemResponse> items,
        BigDecimal subtotal,
        int itemCount
) {
    public static CartResponse from(Cart cart) {
        List<CartItemResponse> items = cart.getItems().stream().map(CartItemResponse::from).toList();
        BigDecimal subtotal = items.stream()
                .map(CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(cart.getId(), items, subtotal, items.size());
    }
}
