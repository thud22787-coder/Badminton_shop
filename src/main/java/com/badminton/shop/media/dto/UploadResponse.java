package com.badminton.shop.media.dto;

/**
 * Khớp docs/API.md § 8. Media. `key` là thứ lưu xuống DB (product_images.url lưu key này
 * qua StorageService.resolveUrl), `url` là đường dẫn client gọi được ngay.
 */
public record UploadResponse(String key, String url) {
}
