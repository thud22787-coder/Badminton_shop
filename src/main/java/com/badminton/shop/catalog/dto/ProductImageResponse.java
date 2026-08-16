package com.badminton.shop.catalog.dto;

import com.badminton.shop.catalog.entity.ProductImage;

public record ProductImageResponse(Long id, String url, boolean isPrimary, int sortOrder) {
    public static ProductImageResponse from(ProductImage image) {
        return new ProductImageResponse(image.getId(), image.getUrl(), image.isPrimary(), image.getSortOrder());
    }
}
