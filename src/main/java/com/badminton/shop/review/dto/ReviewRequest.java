package com.badminton.shop.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Khớp docs/API.md § 7. Reviews (POST/PUT). */
public record ReviewRequest(
        @Min(value = 1, message = "Điểm đánh giá phải từ 1 đến 5")
        @Max(value = 5, message = "Điểm đánh giá phải từ 1 đến 5")
        int rating,

        @Size(max = 2000, message = "Nhận xét tối đa 2000 ký tự")
        String comment
) {
}
