package com.badminton.shop.admin.controller;

import com.badminton.shop.admin.dto.AdjustStockRequest;
import com.badminton.shop.admin.dto.InventoryItemResponse;
import com.badminton.shop.admin.service.AdminInventoryService;
import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.common.dto.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** Khớp docs/API.md § 9.2 Admin — Inventory. 👑 STAFF + ADMIN (ADR-015). */
@RestController
@RequestMapping("/api/v1/admin/inventory")
@RequiredArgsConstructor
public class AdminInventoryController {

    private final AdminInventoryService adminInventoryService;

    @GetMapping
    public ApiResponse<PageResponse<InventoryItemResponse>> list(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean lowStock,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(adminInventoryService.list(q, lowStock, safePage, safeSize));
    }

    @PatchMapping("/{variantId}")
    public ApiResponse<InventoryItemResponse> adjust(@PathVariable Long variantId,
                                                       @Valid @RequestBody AdjustStockRequest request) {
        return ApiResponse.ok(adminInventoryService.adjust(variantId, request));
    }
}
