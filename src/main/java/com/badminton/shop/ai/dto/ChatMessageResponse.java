package com.badminton.shop.ai.dto;

import com.badminton.shop.ai.entity.ChatMessage;
import com.badminton.shop.ai.entity.MessageRole;

import java.time.Instant;
import java.util.List;

/** Một tin nhắn trong lịch sử hội thoại (GET /chat/sessions/{id}/messages). */
public record ChatMessageResponse(
        Long id,
        MessageRole role,
        String content,
        List<Long> retrievedProductIds,
        Instant createdAt
) {
    public static ChatMessageResponse from(ChatMessage message) {
        return new ChatMessageResponse(
                message.getId(), message.getRole(), message.getContent(),
                message.getRetrievedProductIds(), message.getCreatedAt());
    }
}
