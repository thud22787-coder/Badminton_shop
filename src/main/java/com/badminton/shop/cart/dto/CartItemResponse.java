package com.badminton.shop.cart.dto;

import com.badminton.shop.cart.entity.CartItem;
import com.badminton.shop.catalog.entity.ProductVariant;
import com.badminton.shop.catalog.util.ImageResolver;
import com.badminton.shop.catalog.util.PriceCalculator;

import java.math.BigDecimal;

/** Khớp docs/API.md § GET /cart (mỗi phần tử trong items[]). */
public record CartItemResponse(
        Long id,
        Long variantId,
        String productName,
        String variantName,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal,
        String image,
        int stockQuantity
) {
    public static CartItemResponse from(CartItem item) {
        ProductVariant variant = item.getVariant();
        BigDecimal unitPrice = PriceCalculator.effectivePrice(variant);
        BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()));
        return new CartItemResponse(
                item.getId(),
                variant.getId(),
                variant.getProduct().getName(),
                variant.getVariantName(),
                unitPrice,
                item.getQuantity(),
                lineTotal,
                ImageResolver.primaryImageUrl(variant.getProduct()),
                variant.getStockQuantity());
    }
}
