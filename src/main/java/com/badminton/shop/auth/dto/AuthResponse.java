package com.badminton.shop.auth.dto;

/** Khớp docs/API.md § Auth: { user, accessToken, refreshToken, expiresIn } */
public record AuthResponse(
        UserSummaryResponse user,
        String accessToken,
        String refreshToken,
        long expiresIn
) {
}
