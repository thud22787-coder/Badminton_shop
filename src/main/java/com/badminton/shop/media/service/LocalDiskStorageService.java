package com.badminton.shop.media.service;

import com.badminton.shop.common.exception.AppException;
import com.badminton.shop.common.exception.ErrorCode;
import com.badminton.shop.media.config.StorageProperties;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Lưu file trên disk của server (ADR-014). Quy tắc an toàn bắt buộc:
 * - Tên file trên disk = UUID + đuôi suy ra từ MAGIC BYTES, không bao giờ dùng tên client gửi lên.
 * - Loại file xác định bằng magic bytes, không tin Content-Type header hay đuôi file.
 * - Mọi key phải nằm trong thư mục gốc sau khi normalize (chặn path traversal "../").
 */
@Service
@RequiredArgsConstructor
public class LocalDiskStorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalDiskStorageService.class);

    /** Đủ để nhận diện JPEG/PNG/WEBP (WEBP cần tới byte thứ 12). */
    private static final int MAGIC_BYTES_LENGTH = 12;

    private final StorageProperties properties;

    @Override
    public String store(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR,
                    "File tải lên không được để trống");
        }
        if (file.getSize() > properties.getMaxFileSize()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR,
                    "File vượt quá dung lượng cho phép (" + (properties.getMaxFileSize() / 1024 / 1024) + "MB)");
        }

        String extension = detectImageExtension(file);
        String key = folder + "/" + UUID.randomUUID() + "." + extension;
        Path target = resolveKeyToPath(key);

        try {
            Files.createDirectories(target.getParent());
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Không ghi được file vào " + target, ex);
        }
        return key;
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolveKeyToPath(key));
        } catch (IOException ex) {
            // Không phá luồng nghiệp vụ chỉ vì xóa file lỗi — bản ghi DB mới là nguồn sự thật.
            log.warn("Không xóa được file storage key={}", key, ex);
        }
    }

    @Override
    public String resolveUrl(String key) {
        return "/api/v1/media/" + key;
    }

    /**
     * Ghép key vào thư mục gốc và kiểm tra kết quả vẫn nằm TRONG thư mục gốc —
     * chặn key kiểu "../../etc/passwd".
     */
    private Path resolveKeyToPath(String key) {
        Path root = Paths.get(properties.getLocalPath()).toAbsolutePath().normalize();
        Path resolved = root.resolve(key).normalize();
        if (!resolved.startsWith(root)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR,
                    "Đường dẫn file không hợp lệ");
        }
        return resolved;
    }

    /** Trả về đuôi file ("jpg"/"png"/"webp") suy ra từ magic bytes; ném lỗi nếu không phải ảnh hợp lệ. */
    private String detectImageExtension(MultipartFile file) {
        byte[] header = new byte[MAGIC_BYTES_LENGTH];
        int read;
        try (InputStream in = file.getInputStream()) {
            read = in.readNBytes(header, 0, MAGIC_BYTES_LENGTH);
        } catch (IOException ex) {
            throw new IllegalStateException("Không đọc được file tải lên", ex);
        }

        if (read >= 3 && (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (read >= 8 && (header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G'
                && (header[4] & 0xFF) == 0x0D && (header[5] & 0xFF) == 0x0A
                && (header[6] & 0xFF) == 0x1A && (header[7] & 0xFF) == 0x0A) {
            return "png";
        }
        if (read >= 12 && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            return "webp";
        }
        throw new AppException(ErrorCode.VALIDATION_ERROR,
                "Chỉ chấp nhận ảnh JPEG, PNG hoặc WEBP");
    }
}
