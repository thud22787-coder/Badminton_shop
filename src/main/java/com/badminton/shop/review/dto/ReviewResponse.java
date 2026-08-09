package com.badminton.shop.review.dto;

import com.badminton.shop.review.entity.Review;

import java.time.Instant;

/** Khớp docs/API.md § 7. Reviews. Chỉ lộ tên người đánh giá, không lộ email. */
public record ReviewResponse(
        Long id,
        Long userId,
        String userFullName,
        int rating,
        String comment,
        Instant createdAt
) {
    public static ReviewResponse from(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getUser().getId(),
                review.getUser().getFullName(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt());
    }
}
