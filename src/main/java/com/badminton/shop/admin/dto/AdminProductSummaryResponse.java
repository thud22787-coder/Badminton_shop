package com.badminton.shop.admin.dto;

import com.badminton.shop.catalog.entity.Product;
import com.badminton.shop.catalog.entity.ProductStatus;

import java.math.BigDecimal;
import java.time.Instant;

/** Khớp docs/API.md § 9.3 GET /admin/products — khác bản public: hiện cả HIDDEN và tổng tồn kho. */
public record AdminProductSummaryResponse(
        Long id,
        String name,
        String slug,
        String brandName,
        String categoryName,
        BigDecimal basePrice,
        BigDecimal salePrice,
        ProductStatus status,
        int variantCount,
        int totalStock,
        Instant updatedAt
) {
    public static AdminProductSummaryResponse from(Product product) {
        return new AdminProductSummaryResponse(
                product.getId(),
                product.getName(),
                product.getSlug(),
                product.getBrand().getName(),
                product.getCategory().getName(),
                product.getBasePrice(),
                product.getSalePrice(),
                product.getStatus(),
                product.getVariants().size(),
                product.getVariants().stream().mapToInt(v -> v.getStockQuantity()).sum(),
                product.getUpdatedAt());
    }
}
