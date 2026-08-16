package com.badminton.shop.admin.dto;

import java.math.BigDecimal;

/** Khớp docs/API.md § 9.6 GET /admin/dashboard/top-products. */
public record TopProductResponse(
        Long productId,
        String productName,
        long quantitySold,
        BigDecimal revenue
) {
}
