package com.badminton.shop.ai.dto;

import com.badminton.shop.ai.entity.ChatChannel;

/** Body tùy chọn cho POST /chat/sessions. channel null -> mặc định WEB. */
public record CreateSessionRequest(ChatChannel channel) {
}
