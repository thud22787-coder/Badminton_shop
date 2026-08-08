package com.badminton.shop.catalog.dto;

import com.badminton.shop.catalog.entity.Product;
import com.badminton.shop.catalog.entity.ProductVariant;

import java.math.BigDecimal;

public record ProductVariantResponse(
        Long id,
        String sku,
        String variantName,
        BigDecimal price,
        int stockQuantity
) {
    public static ProductVariantResponse from(ProductVariant variant) {
        Product product = variant.getProduct();
        BigDecimal effectivePrice = variant.getPriceOverride() != null
                ? variant.getPriceOverride()
                : (product.getSalePrice() != null ? product.getSalePrice() : product.getBasePrice());
        return new ProductVariantResponse(
                variant.getId(), variant.getSku(), variant.getVariantName(),
                effectivePrice, variant.getStockQuantity());
    }
}
