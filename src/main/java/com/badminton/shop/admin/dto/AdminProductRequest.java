package com.badminton.shop.admin.dto;

import com.badminton.shop.catalog.entity.ProductStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Khớp docs/API.md § 9.3 POST/PUT /admin/products. */
public record AdminProductRequest(
        @NotBlank(message = "Tên sản phẩm không được để trống")
        @Size(max = 255, message = "Tên sản phẩm tối đa 255 ký tự")
        String name,

        @NotBlank(message = "Slug không được để trống")
        @Size(max = 280, message = "Slug tối đa 280 ký tự")
        String slug,

        String description,

        @NotNull(message = "brandId không được để trống")
        Long brandId,

        @NotNull(message = "categoryId không được để trống")
        Long categoryId,

        @NotNull(message = "basePrice không được để trống")
        @DecimalMin(value = "0", message = "basePrice không được âm")
        BigDecimal basePrice,

        @DecimalMin(value = "0", message = "salePrice không được âm")
        BigDecimal salePrice,

        @NotNull(message = "status không được để trống")
        ProductStatus status
) {
}
