package com.badminton.shop.catalog.dto;

import com.badminton.shop.catalog.entity.Brand;

/** Tham chiếu gọn của Brand, dùng lồng trong ProductSummaryResponse/ProductDetailResponse. */
public record BrandRef(Long id, String name, String slug) {
    public static BrandRef from(Brand brand) {
        return new BrandRef(brand.getId(), brand.getName(), brand.getSlug());
    }
}
