package com.badminton.shop.catalog.dto;

import com.badminton.shop.catalog.entity.Category;

/** Tham chiếu gọn của Category, dùng lồng trong ProductDetailResponse. */
public record CategoryRef(Long id, String name, String slug) {
    public static CategoryRef from(Category category) {
        return new CategoryRef(category.getId(), category.getName(), category.getSlug());
    }
}
