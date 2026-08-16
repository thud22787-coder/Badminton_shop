package com.badminton.shop.media.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * Trừu tượng nơi lưu file (ADR-014). Hiện chỉ có LocalDiskStorageService; khi lên production
 * sẽ THÊM impl mới (S3/MinIO) + ADR mới supersede ADR-014, KHÔNG sửa impl local thành gọi S3.
 * Code nghiệp vụ chỉ được đụng interface này, không gọi thẳng java.io.File/Files.
 */
public interface StorageService {

    /**
     * Lưu file vào folder logic (vd: "products") và trả về key định danh
     * (vd: "products/3f2b....jpg") — key này là thứ lưu xuống DB, không phải URL đầy đủ.
     */
    String store(MultipartFile file, String folder);

    /** Xóa file theo key. Không ném lỗi nếu file đã không còn. */
    void delete(String key);

    /** Đổi key thành URL client gọi được. */
    String resolveUrl(String key);
}
