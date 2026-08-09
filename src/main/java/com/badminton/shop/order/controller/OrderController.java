package com.badminton.shop.order.controller;

import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.common.dto.PageResponse;
import com.badminton.shop.common.security.UserPrincipal;
import com.badminton.shop.order.dto.CheckoutRequest;
import com.badminton.shop.order.dto.OrderDetailResponse;
import com.badminton.shop.order.dto.OrderSummaryResponse;
import com.badminton.shop.order.entity.OrderStatus;
import com.badminton.shop.order.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Khớp docs/API.md § 5. Orders & Checkout. Toàn bộ endpoint yêu cầu đăng nhập (🔐). */
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<ApiResponse<OrderDetailResponse>> checkout(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CheckoutRequest request,
            HttpServletRequest httpRequest) {
        OrderDetailResponse response = orderService.checkout(principal.getId(), request, clientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @GetMapping
    public ApiResponse<PageResponse<OrderSummaryResponse>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0); // page âm -> PageRequest.of ném IllegalArgumentException (500)
        return ApiResponse.ok(orderService.listOrders(principal.getId(), status, safePage, safeSize));
    }

    @GetMapping("/{orderCode}")
    public ApiResponse<OrderDetailResponse> getByCode(@AuthenticationPrincipal UserPrincipal principal,
                                                       @PathVariable String orderCode) {
        return ApiResponse.ok(orderService.getByCode(principal.getId(), orderCode));
    }

    @PostMapping("/{orderCode}/cancel")
    public ApiResponse<OrderDetailResponse> cancel(@AuthenticationPrincipal UserPrincipal principal,
                                                    @PathVariable String orderCode) {
        return ApiResponse.ok(orderService.cancel(principal.getId(), orderCode));
    }

    /** Ưu tiên X-Forwarded-For nếu app chạy sau reverse proxy/load balancer. */
    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
