package com.badminton.shop.admin.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Gắn 1 ảnh vào sản phẩm. `url` lấy từ kết quả POST /admin/media/upload (field `url`),
 * hoặc URL ngoài nếu ảnh host ở nơi khác — upload và gắn ảnh là 2 bước tách bạch (ADR-014).
 */
public record AdminProductImageRequest(
        @NotBlank(message = "url không được để trống")
        @Size(max = 500, message = "url tối đa 500 ký tự")
        String url,

        @Min(value = 0, message = "sortOrder không được âm")
        int sortOrder,

        boolean isPrimary
) {
}
