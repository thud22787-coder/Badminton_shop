package com.badminton.shop.admin.controller;

import com.badminton.shop.admin.dto.AdminOrderDetailResponse;
import com.badminton.shop.admin.dto.AdminOrderSummaryResponse;
import com.badminton.shop.admin.dto.UpdateOrderStatusRequest;
import com.badminton.shop.admin.service.AdminOrderService;
import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.common.dto.PageResponse;
import com.badminton.shop.order.entity.OrderStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/** Khớp docs/API.md § 9.1 Admin — Orders. 👑 STAFF + ADMIN (ADR-015). */
@RestController
@RequestMapping("/api/v1/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final AdminOrderService adminOrderService;

    @GetMapping
    public ApiResponse<PageResponse<AdminOrderSummaryResponse>> list(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) String orderCode,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(adminOrderService.list(status, orderCode, email, from, to, safePage, safeSize));
    }

    @GetMapping("/{orderCode}")
    public ApiResponse<AdminOrderDetailResponse> getByCode(@PathVariable String orderCode) {
        return ApiResponse.ok(adminOrderService.getByCode(orderCode));
    }

    @PatchMapping("/{orderCode}/status")
    public ApiResponse<AdminOrderDetailResponse> updateStatus(@PathVariable String orderCode,
                                                                @Valid @RequestBody UpdateOrderStatusRequest request) {
        return ApiResponse.ok(adminOrderService.updateStatus(orderCode, request.status()));
    }
}
