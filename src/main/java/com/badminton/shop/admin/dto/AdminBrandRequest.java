package com.badminton.shop.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminBrandRequest(
        @NotBlank(message = "Tên thương hiệu không được để trống")
        @Size(max = 150, message = "Tên thương hiệu tối đa 150 ký tự")
        String name,

        @NotBlank(message = "Slug không được để trống")
        @Size(max = 180, message = "Slug tối đa 180 ký tự")
        String slug,

        @Size(max = 500, message = "logoUrl tối đa 500 ký tự")
        String logoUrl,

        String description
) {
}
