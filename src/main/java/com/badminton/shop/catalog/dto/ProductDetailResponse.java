package com.badminton.shop.catalog.dto;

import com.badminton.shop.catalog.entity.ProductStatus;

import java.math.BigDecimal;
import java.util.List;

/** Khớp docs/API.md § GET /products/{slug}. */
public record ProductDetailResponse(
        Long id,
        String name,
        String slug,
        String description,
        BrandRef brand,
        CategoryRef category,
        BigDecimal basePrice,
        BigDecimal salePrice,
        BigDecimal ratingAvg,
        int ratingCount,
        ProductStatus status,
        List<ProductAttributeResponse> attributes,
        List<ProductVariantResponse> variants,
        List<ProductImageResponse> images
) {
}
