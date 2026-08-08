package com.badminton.shop.catalog.controller;

import com.badminton.shop.catalog.dto.CategoryResponse;
import com.badminton.shop.catalog.service.CategoryService;
import com.badminton.shop.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Khớp docs/API.md § 3. Catalog (phần categories) — 🔓 public, trả về dạng cây. */
@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ApiResponse<List<CategoryResponse>> listTree() {
        return ApiResponse.ok(categoryService.listTree());
    }
}
