package com.badminton.shop.catalog.dto;

import com.badminton.shop.catalog.entity.ProductVariant;
import com.badminton.shop.catalog.util.PriceCalculator;

import java.math.BigDecimal;

public record ProductVariantResponse(
        Long id,
        String sku,
        String variantName,
        BigDecimal price,
        int stockQuantity
) {
    public static ProductVariantResponse from(ProductVariant variant) {
        return new ProductVariantResponse(
                variant.getId(), variant.getSku(), variant.getVariantName(),
                PriceCalculator.effectivePrice(variant), variant.getStockQuantity());
    }
}
