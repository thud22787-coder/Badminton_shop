package com.badminton.shop.review.controller;

import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.common.dto.PageResponse;
import com.badminton.shop.common.security.UserPrincipal;
import com.badminton.shop.review.dto.ReviewRequest;
import com.badminton.shop.review.dto.ReviewResponse;
import com.badminton.shop.review.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Khớp docs/API.md § 7. Reviews. Route nằm dưới 2 tiền tố khác nhau
 * (/products/{slug}/reviews cho collection thuộc sản phẩm, /reviews/{id} cho từng review)
 * nên class chỉ khai báo tiền tố chung /api/v1.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    /** 🔓 public */
    @GetMapping("/products/{slug}/reviews")
    public ApiResponse<PageResponse<ReviewResponse>> listByProduct(
            @PathVariable String slug,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(reviewService.listByProductSlug(slug, safePage, safeSize));
    }

    /** 🔐 cần đăng nhập */
    @PostMapping("/products/{slug}/reviews")
    public ResponseEntity<ApiResponse<ReviewResponse>> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String slug,
            @Valid @RequestBody ReviewRequest request) {
        ReviewResponse response = reviewService.create(principal.getId(), slug, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    /** 🔐 chỉ chủ sở hữu */
    @PutMapping("/reviews/{id}")
    public ApiResponse<ReviewResponse> update(@AuthenticationPrincipal UserPrincipal principal,
                                               @PathVariable Long id,
                                               @Valid @RequestBody ReviewRequest request) {
        return ApiResponse.ok(reviewService.update(principal.getId(), id, request));
    }

    /** 🔐 chỉ chủ sở hữu */
    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal,
                                        @PathVariable Long id) {
        reviewService.delete(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
