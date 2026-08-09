package com.badminton.shop.admin.dto;

import jakarta.validation.constraints.NotNull;

import java.util.Map;

/**
 * Ghi đè TOÀN BỘ bộ thuộc tính key-value của sản phẩm (PUT, không phải PATCH).
 * Cấu trúc key-value giữ nguyên vì là nền tảng cho AI tư vấn ở Phase 4 — không được
 * thay bằng cột cứng (xem PROJECT_CONTEXT.md § Important Constraints).
 */
public record AdminAttributesRequest(
        @NotNull(message = "attributes không được để trống")
        Map<String, String> attributes
) {
}
