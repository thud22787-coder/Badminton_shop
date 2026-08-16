package com.badminton.shop.catalog.dto;

import com.badminton.shop.catalog.entity.ProductAttribute;

public record ProductAttributeResponse(String key, String value) {
    public static ProductAttributeResponse from(ProductAttribute attribute) {
        return new ProductAttributeResponse(attribute.getAttrKey(), attribute.getAttrValue());
    }
}
