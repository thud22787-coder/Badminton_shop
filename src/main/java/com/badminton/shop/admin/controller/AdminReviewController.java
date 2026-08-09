package com.badminton.shop.admin.controller;

import com.badminton.shop.review.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Khớp docs/API.md § 9.5 Admin — Reviews (kiểm duyệt). 👑 STAFF + ADMIN (ADR-015).
 * Phase 3 chỉ có XÓA CỨNG: bảng `reviews` không có cột status/is_hidden nên chưa ẩn mềm được
 * (xem PHASE3_SCOPE.md § 1 — muốn ẩn mềm phải thêm migration mới).
 */
@RestController
@RequestMapping("/api/v1/admin/reviews")
@RequiredArgsConstructor
public class AdminReviewController {

    private final ReviewService reviewService;

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        reviewService.deleteByModerator(id);
        return ResponseEntity.noContent().build();
    }
}
