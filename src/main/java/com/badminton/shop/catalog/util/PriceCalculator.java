package com.badminton.shop.catalog.util;

import com.badminton.shop.catalog.entity.Product;
import com.badminton.shop.catalog.entity.ProductVariant;

import java.math.BigDecimal;

/**
 * Giá hiệu lực dùng thống nhất ở mọi nơi hiển thị/tính tiền (catalog, cart, order):
 * ưu tiên price_override của variant, nếu không có thì sale_price, cuối cùng base_price.
 */
public final class PriceCalculator {

    private PriceCalculator() {
    }

    public static BigDecimal effectivePrice(ProductVariant variant) {
        if (variant.getPriceOverride() != null) {
            return variant.getPriceOverride();
        }
        Product product = variant.getProduct();
        return product.getSalePrice() != null ? product.getSalePrice() : product.getBasePrice();
    }
}
