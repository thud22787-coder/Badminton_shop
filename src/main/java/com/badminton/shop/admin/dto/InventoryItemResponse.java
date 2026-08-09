package com.badminton.shop.admin.dto;

import com.badminton.shop.catalog.entity.ProductVariant;

/** Khớp docs/API.md § 9.2 GET /admin/inventory. */
public record InventoryItemResponse(
        Long variantId,
        String sku,
        String variantName,
        Long productId,
        String productName,
        int stockQuantity,
        boolean lowStock
) {
    public static InventoryItemResponse from(ProductVariant variant, int lowStockThreshold) {
        return new InventoryItemResponse(
                variant.getId(),
                variant.getSku(),
                variant.getVariantName(),
                variant.getProduct().getId(),
                variant.getProduct().getName(),
                variant.getStockQuantity(),
                variant.getStockQuantity() <= lowStockThreshold);
    }
}
