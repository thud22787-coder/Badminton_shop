package com.badminton.shop.catalog.dto;

import java.util.List;

/** Khớp docs/API.md § GET /categories — trả về dạng cây (children lồng nhau). */
public record CategoryResponse(
        Long id,
        String name,
        String slug,
        List<CategoryResponse> children
) {
}
