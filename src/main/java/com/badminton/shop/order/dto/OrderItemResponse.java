package com.badminton.shop.order.dto;

import com.badminton.shop.order.entity.OrderItem;

import java.math.BigDecimal;

public record OrderItemResponse(
        String productName,
        String variantName,
        String sku,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal
) {
    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(
                item.getProductName(), item.getVariantName(), item.getSku(),
                item.getUnitPrice(), item.getQuantity(), item.getLineTotal());
    }
}
