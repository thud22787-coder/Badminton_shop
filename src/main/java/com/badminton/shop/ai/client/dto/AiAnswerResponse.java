package com.badminton.shop.ai.client.dto;

import java.util.List;

/**
 * Hợp đồng AI Service -> gateway.
 *
 * `productIds` là kết quả RAG truy hồi. Gateway KHÔNG tin tưởng danh sách này:
 * phải đối chiếu với DB và loại bỏ id không tồn tại hoặc sản phẩm đã ẩn trước khi
 * trả cho client (xem ARCHITECTURE.md — "validate kết quả trả về").
 */
public record AiAnswerResponse(
        String answer,
        List<Long> productIds,
        Integer tokenUsage
) {
}
