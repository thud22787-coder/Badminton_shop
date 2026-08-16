package com.badminton.shop.admin.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Khớp docs/API.md § 9.3 POST/PUT /admin/products/{id}/variants. */
public record AdminVariantRequest(
        @NotBlank(message = "SKU không được để trống")
        @Size(max = 80, message = "SKU tối đa 80 ký tự")
        String sku,

        @NotBlank(message = "Tên biến thể không được để trống")
        @Size(max = 150, message = "Tên biến thể tối đa 150 ký tự")
        String variantName,

        /** null = dùng giá của sản phẩm (xem PriceCalculator). */
        @DecimalMin(value = "0", message = "priceOverride không được âm")
        BigDecimal priceOverride,

        @Min(value = 0, message = "Tồn kho không được âm")
        int stockQuantity
) {
}
