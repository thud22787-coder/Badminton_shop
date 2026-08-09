package com.badminton.shop.admin.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminCategoryRequest(
        @NotBlank(message = "Tên danh mục không được để trống")
        @Size(max = 150, message = "Tên danh mục tối đa 150 ký tự")
        String name,

        @NotBlank(message = "Slug không được để trống")
        @Size(max = 180, message = "Slug tối đa 180 ký tự")
        String slug,

        /** null = danh mục gốc. */
        Long parentId,

        @Min(value = 0, message = "sortOrder không được âm")
        int sortOrder
) {
}
