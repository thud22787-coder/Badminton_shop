package com.badminton.shop.media.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

/** Bind từ application.yml: app.storage.* (xem ADR-014). */
@Component
@ConfigurationProperties(prefix = "app.storage")
@Validated
@Getter
@Setter
public class StorageProperties {

    /** Thư mục gốc lưu file trên disk. Phải nằm trong .gitignore và mount volume khi chạy Docker. */
    @NotBlank(message = "app.storage.local-path không được để trống")
    private String localPath;

    /** Giới hạn kích thước 1 file upload, tính bằng byte. */
    @Positive(message = "app.storage.max-file-size phải lớn hơn 0")
    private long maxFileSize;
}
