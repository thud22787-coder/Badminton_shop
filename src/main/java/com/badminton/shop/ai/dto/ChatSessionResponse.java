package com.badminton.shop.ai.dto;

import com.badminton.shop.ai.entity.ChatChannel;
import com.badminton.shop.ai.entity.ChatSession;

import java.time.Instant;

/** Khớp docs/API.md § 10 POST /chat/sessions. */
public record ChatSessionResponse(
        Long sessionId,
        ChatChannel channel,
        Instant createdAt
) {
    public static ChatSessionResponse from(ChatSession session) {
        return new ChatSessionResponse(session.getId(), session.getChannel(), session.getCreatedAt());
    }
}
