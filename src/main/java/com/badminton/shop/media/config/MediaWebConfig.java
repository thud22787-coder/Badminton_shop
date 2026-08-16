package com.badminton.shop.media.config;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Phục vụ file đã upload qua GET /api/v1/media/** bằng ResourceHandler có sẵn của Spring
 * (tự xử lý Content-Type, cache header, và chặn path traversal) — không tự viết controller
 * đọc file thủ công.
 */
@Configuration
@RequiredArgsConstructor
public class MediaWebConfig implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(MediaWebConfig.class);

    private final StorageProperties properties;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path root = Paths.get(properties.getLocalPath()).toAbsolutePath().normalize();

        // Tạo sẵn thư mục gốc: Path.toUri() chỉ thêm dấu "/" cuối khi thư mục ĐÃ tồn tại,
        // mà thiếu dấu "/" thì Spring ghép sai đường dẫn và mọi request ảnh đều trả 404.
        try {
            Files.createDirectories(root);
        } catch (IOException ex) {
            log.warn("Không tạo được thư mục lưu ảnh {}", root, ex);
        }

        String location = root.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";   // chốt chặn thứ hai, phòng khi tạo thư mục thất bại
        }

        registry.addResourceHandler("/api/v1/media/**").addResourceLocations(location);
    }
}
