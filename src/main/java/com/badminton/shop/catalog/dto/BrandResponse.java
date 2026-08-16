package com.badminton.shop.catalog.dto;

import com.badminton.shop.catalog.entity.Brand;

public record BrandResponse(Long id, String name, String slug, String logoUrl, String description) {
    public static BrandResponse from(Brand brand) {
        return new BrandResponse(brand.getId(), brand.getName(), brand.getSlug(),
                brand.getLogoUrl(), brand.getDescription());
    }
}
