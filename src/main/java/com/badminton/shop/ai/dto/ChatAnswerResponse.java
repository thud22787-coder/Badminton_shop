package com.badminton.shop.ai.dto;

import com.badminton.shop.ai.entity.MessageRole;
import com.badminton.shop.catalog.dto.ProductSummaryResponse;

import java.util.List;

/**
 * Khớp docs/API.md § 10 POST /chat/sessions/{sessionId}/messages.
 * recommendedProducts dùng lại ProductSummaryResponse của catalog để frontend render
 * card sản phẩm y hệt trang danh sách — không định nghĩa DTO sản phẩm riêng cho chat.
 */
public record ChatAnswerResponse(
        MessageRole role,
        String content,
        List<ProductSummaryResponse> recommendedProducts
) {
}
