package com.badminton.shop.ai.client.dto;

import java.util.List;

/**
 * Hợp đồng gateway -> AI Service (nội bộ, KHÔNG phải API public).
 * Xem docs/ARCHITECTURE.md § AI chatbot architecture.
 */
public record AiAnswerRequest(
        Long sessionId,
        String message,
        List<HistoryTurn> history
) {
    /** Một lượt hội thoại trước đó, gửi kèm để AI Service có ngữ cảnh. */
    public record HistoryTurn(String role, String content) {
    }
}
