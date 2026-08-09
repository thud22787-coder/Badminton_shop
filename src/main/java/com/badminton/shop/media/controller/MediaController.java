package com.badminton.shop.media.controller;

import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.media.dto.UploadResponse;
import com.badminton.shop.media.service.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Khớp docs/API.md § 8. Media — 👑 chỉ ADMIN (xem ma trận phân quyền ADR-015).
 * GET /api/v1/media/** (đọc file) do MediaWebConfig phục vụ, không nằm ở controller này.
 * Upload chỉ trả key/url; việc gắn ảnh vào sản phẩm là API riêng của admin.
 */
@RestController
@RequestMapping("/api/v1/admin/media")
@RequiredArgsConstructor
public class MediaController {

    private static final String PRODUCT_FOLDER = "products";

    private final StorageService storageService;

    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<UploadResponse>> upload(@RequestParam("file") MultipartFile file) {
        String key = storageService.store(file, PRODUCT_FOLDER);
        UploadResponse response = new UploadResponse(key, storageService.resolveUrl(key));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    /**
     * key có dạng "products/<uuid>.jpg" — chứa dấu "/" nên truyền qua query param
     * thay vì path variable (path variable sẽ bị cắt ở dấu "/").
     */
    @DeleteMapping
    public ResponseEntity<Void> delete(@RequestParam("key") String key) {
        storageService.delete(key);
        return ResponseEntity.noContent().build();
    }
}
