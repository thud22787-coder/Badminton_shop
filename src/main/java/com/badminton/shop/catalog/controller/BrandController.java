package com.badminton.shop.catalog.controller;

import com.badminton.shop.catalog.dto.BrandResponse;
import com.badminton.shop.catalog.service.BrandService;
import com.badminton.shop.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Khớp docs/API.md § 3. Catalog (phần brands) — 🔓 public. */
@RestController
@RequestMapping("/api/v1/brands")
@RequiredArgsConstructor
public class BrandController {

    private final BrandService brandService;

    @GetMapping
    public ApiResponse<List<BrandResponse>> listAll() {
        return ApiResponse.ok(brandService.listAll());
    }
}
