package com.badminton.shop.auth.dto;

/** Khớp docs/API.md § POST /auth/refresh: { accessToken, refreshToken, expiresIn } */
public record TokenPairResponse(
        String accessToken,
        String refreshToken,
        long expiresIn
) {
}
