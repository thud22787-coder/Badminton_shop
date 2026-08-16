package com.badminton.shop.catalog.dto;

import com.badminton.shop.catalog.entity.ProductStatus;

import java.math.BigDecimal;

/** Khớp docs/API.md § GET /products (mỗi phần tử trong content[]). */
public record ProductSummaryResponse(
        Long id,
        String name,
        String slug,
        BrandRef brand,
        BigDecimal basePrice,
        BigDecimal salePrice,
        BigDecimal ratingAvg,
        int ratingCount,
        String primaryImage,
        ProductStatus status
) {
}
