package com.badminton.shop.catalog.util;

import com.badminton.shop.catalog.entity.Product;
import com.badminton.shop.catalog.entity.ProductVariant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Giá hiệu lực quyết định số tiền khách trả và số tiền snapshot vào order_items,
 * nên 3 nhánh của nó phải được khóa lại bằng test: priceOverride > salePrice > basePrice.
 */
class PriceCalculatorTest {

    private static ProductVariant variantOf(BigDecimal basePrice, BigDecimal salePrice, BigDecimal priceOverride) {
        Product product = Product.builder()
                .basePrice(basePrice)
                .salePrice(salePrice)
                .build();
        return ProductVariant.builder()
                .product(product)
                .priceOverride(priceOverride)
                .build();
    }

    @Test
    @DisplayName("priceOverride của variant thắng mọi giá khác")
    void priceOverrideThuocVeVariantDuocUuTienCaoNhat() {
        ProductVariant variant = variantOf(
                new BigDecimal("2000000"), new BigDecimal("1800000"), new BigDecimal("1500000"));

        assertThat(PriceCalculator.effectivePrice(variant)).isEqualByComparingTo("1500000");
    }

    @Test
    @DisplayName("Không có priceOverride thì dùng salePrice của sản phẩm")
    void khongCoOverrideThiDungSalePrice() {
        ProductVariant variant = variantOf(
                new BigDecimal("2000000"), new BigDecimal("1800000"), null);

        assertThat(PriceCalculator.effectivePrice(variant)).isEqualByComparingTo("1800000");
    }

    @Test
    @DisplayName("Không có cả override lẫn salePrice thì dùng basePrice")
    void khongCoOverrideVaSalePriceThiDungBasePrice() {
        ProductVariant variant = variantOf(new BigDecimal("2000000"), null, null);

        assertThat(PriceCalculator.effectivePrice(variant)).isEqualByComparingTo("2000000");
    }

    @Test
    @DisplayName("priceOverride = 0 vẫn được tôn trọng, không bị coi như chưa đặt giá")
    void priceOverrideBangKhongVanDuocTonTrong() {
        // BigDecimal.ZERO khác null: hàng tặng kèm giá 0đ phải ra 0, không rơi về basePrice.
        ProductVariant variant = variantOf(
                new BigDecimal("2000000"), new BigDecimal("1800000"), BigDecimal.ZERO);

        assertThat(PriceCalculator.effectivePrice(variant)).isEqualByComparingTo("0");
    }
}
