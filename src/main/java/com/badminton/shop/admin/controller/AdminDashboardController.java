package com.badminton.shop.admin.controller;

import com.badminton.shop.admin.dto.DashboardSummaryResponse;
import com.badminton.shop.admin.dto.TopProductResponse;
import com.badminton.shop.admin.service.AdminDashboardService;
import com.badminton.shop.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

/** Khớp docs/API.md § 9.6 Admin — Dashboard. 👑 CHỈ ADMIN (ADR-015). */
@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    /** Không truyền from/to thì mặc định 30 ngày gần nhất. */
    @GetMapping("/summary")
    public ApiResponse<DashboardSummaryResponse> summary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return ApiResponse.ok(adminDashboardService.summary(from, to));
    }

    @GetMapping("/top-products")
    public ApiResponse<List<TopProductResponse>> topProducts(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "10") int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        return ApiResponse.ok(adminDashboardService.topProducts(from, to, safeLimit));
    }
}
