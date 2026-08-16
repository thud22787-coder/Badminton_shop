package com.badminton.shop.catalog.controller;

import com.badminton.shop.catalog.dto.ProductDetailResponse;
import com.badminton.shop.catalog.dto.ProductSummaryResponse;
import com.badminton.shop.catalog.service.ProductService;
import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.common.dto.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/** Khớp docs/API.md § 3. Catalog (phần products) — toàn bộ endpoint 🔓 public. */
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public ApiResponse<PageResponse<ProductSummaryResponse>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String attr,
            @RequestParam(required = false) BigDecimal priceMin,
            @RequestParam(required = false) BigDecimal priceMax,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        int safeSize = Math.min(Math.max(size, 1), 100); // chặn size quá lớn gây quá tải
        int safePage = Math.max(page, 0); // page âm -> PageRequest.of ném IllegalArgumentException (500)
        return ApiResponse.ok(productService.search(q, brand, category, attr, priceMin, priceMax, sort, safePage, safeSize));
    }

    @GetMapping("/{slug}")
    public ApiResponse<ProductDetailResponse> getBySlug(@PathVariable String slug) {
        return ApiResponse.ok(productService.getBySlug(slug));
    }
}
