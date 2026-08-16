package com.badminton.shop.admin.controller;

import com.badminton.shop.admin.dto.AdminAttributesRequest;
import com.badminton.shop.admin.dto.AdminProductImageRequest;
import com.badminton.shop.admin.dto.AdminProductRequest;
import com.badminton.shop.admin.dto.AdminProductSummaryResponse;
import com.badminton.shop.admin.dto.AdminVariantRequest;
import com.badminton.shop.admin.service.AdminProductService;
import com.badminton.shop.catalog.dto.ProductDetailResponse;
import com.badminton.shop.catalog.entity.ProductStatus;
import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.common.dto.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Khớp docs/API.md § 9.3 Admin — Products. 👑 CHỈ ADMIN cho thao tác ghi, STAFF được GET
 * (ma trận phân quyền khai báo tập trung ở SecurityConfig, xem ADR-015).
 */
@RestController
@RequestMapping("/api/v1/admin/products")
@RequiredArgsConstructor
public class AdminProductController {

    private final AdminProductService adminProductService;

    @GetMapping
    public ApiResponse<PageResponse<AdminProductSummaryResponse>> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(adminProductService.list(q, status, safePage, safeSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductDetailResponse> getById(@PathVariable Long id) {
        return ApiResponse.ok(adminProductService.getById(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProductDetailResponse>> create(
            @Valid @RequestBody AdminProductRequest request) {
        ProductDetailResponse response = adminProductService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PutMapping("/{id}")
    public ApiResponse<ProductDetailResponse> update(@PathVariable Long id,
                                                       @Valid @RequestBody AdminProductRequest request) {
        return ApiResponse.ok(adminProductService.update(id, request));
    }

    /** Xóa MỀM (status = HIDDEN) — không xóa row, xem AdminProductService.softDelete. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> softDelete(@PathVariable Long id) {
        adminProductService.softDelete(id);
        return ResponseEntity.noContent().build();
    }

    // ----- Variants -----

    @PostMapping("/{id}/variants")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> addVariant(
            @PathVariable Long id, @Valid @RequestBody AdminVariantRequest request) {
        ProductDetailResponse response = adminProductService.addVariant(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PutMapping("/{id}/variants/{variantId}")
    public ApiResponse<ProductDetailResponse> updateVariant(@PathVariable Long id,
                                                              @PathVariable Long variantId,
                                                              @Valid @RequestBody AdminVariantRequest request) {
        return ApiResponse.ok(adminProductService.updateVariant(id, variantId, request));
    }

    @DeleteMapping("/{id}/variants/{variantId}")
    public ApiResponse<ProductDetailResponse> deleteVariant(@PathVariable Long id,
                                                              @PathVariable Long variantId) {
        return ApiResponse.ok(adminProductService.deleteVariant(id, variantId));
    }

    // ----- Attributes -----

    /** Ghi đè toàn bộ bộ thuộc tính key-value. */
    @PutMapping("/{id}/attributes")
    public ApiResponse<ProductDetailResponse> replaceAttributes(
            @PathVariable Long id, @Valid @RequestBody AdminAttributesRequest request) {
        return ApiResponse.ok(adminProductService.replaceAttributes(id, request));
    }

    // ----- Images -----

    @PostMapping("/{id}/images")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> addImage(
            @PathVariable Long id, @Valid @RequestBody AdminProductImageRequest request) {
        ProductDetailResponse response = adminProductService.addImage(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @DeleteMapping("/{id}/images/{imageId}")
    public ApiResponse<ProductDetailResponse> deleteImage(@PathVariable Long id,
                                                            @PathVariable Long imageId) {
        return ApiResponse.ok(adminProductService.deleteImage(id, imageId));
    }

    @PatchMapping("/{id}/images/{imageId}/primary")
    public ApiResponse<ProductDetailResponse> setPrimaryImage(@PathVariable Long id,
                                                                @PathVariable Long imageId) {
        return ApiResponse.ok(adminProductService.setPrimaryImage(id, imageId));
    }
}
