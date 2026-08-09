package com.badminton.shop.admin.controller;

import com.badminton.shop.admin.dto.AdminBrandRequest;
import com.badminton.shop.admin.dto.AdminCategoryRequest;
import com.badminton.shop.admin.service.AdminTaxonomyService;
import com.badminton.shop.catalog.dto.BrandResponse;
import com.badminton.shop.catalog.dto.CategoryRef;
import com.badminton.shop.common.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Khớp docs/API.md § 9.3 Admin — Brands &amp; Categories. 👑 CHỈ ADMIN cho thao tác ghi.
 * Đọc danh sách vẫn dùng endpoint public sẵn có (GET /api/v1/brands, /api/v1/categories) —
 * không viết lại API đọc trùng chức năng.
 */
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminTaxonomyController {

    private final AdminTaxonomyService adminTaxonomyService;

    // ----- Brands -----

    @PostMapping("/brands")
    public ResponseEntity<ApiResponse<BrandResponse>> createBrand(
            @Valid @RequestBody AdminBrandRequest request) {
        BrandResponse response = adminTaxonomyService.createBrand(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PutMapping("/brands/{id}")
    public ApiResponse<BrandResponse> updateBrand(@PathVariable Long id,
                                                    @Valid @RequestBody AdminBrandRequest request) {
        return ApiResponse.ok(adminTaxonomyService.updateBrand(id, request));
    }

    @DeleteMapping("/brands/{id}")
    public ResponseEntity<Void> deleteBrand(@PathVariable Long id) {
        adminTaxonomyService.deleteBrand(id);
        return ResponseEntity.noContent().build();
    }

    // ----- Categories -----

    @PostMapping("/categories")
    public ResponseEntity<ApiResponse<CategoryRef>> createCategory(
            @Valid @RequestBody AdminCategoryRequest request) {
        CategoryRef response = adminTaxonomyService.createCategory(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PutMapping("/categories/{id}")
    public ApiResponse<CategoryRef> updateCategory(@PathVariable Long id,
                                                     @Valid @RequestBody AdminCategoryRequest request) {
        return ApiResponse.ok(adminTaxonomyService.updateCategory(id, request));
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long id) {
        adminTaxonomyService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }
}
