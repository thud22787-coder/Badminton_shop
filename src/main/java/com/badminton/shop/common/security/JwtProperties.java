package com.badminton.shop.common.security;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

/**
 * Bind từ application.yml: app.jwt.*
 * @Validated để Spring validate ngay lúc khởi động (fail-fast) nếu thiếu/quá ngắn JWT_SECRET.
 * Lưu ý: application.yml khai báo "secret: ${JWT_SECRET}" KHÔNG có giá trị mặc định, nhưng
 * Spring không throw khi placeholder không resolve được — nó bind luôn chuỗi ký tự thô
 * "${JWT_SECRET}" (13 ký tự). @NotBlank sẽ KHÔNG bắt được trường hợp này vì chuỗi đó
 * không rỗng; @Size(min=32) bắt được vì 13 < 32, đồng thời đúng luôn yêu cầu độ dài khóa HS256.
 */
@Component
@ConfigurationProperties(prefix = "app.jwt")
@Validated
@Getter
@Setter
public class JwtProperties {

    /** Khóa ký HMAC — tối thiểu 32 bytes (256 bit) cho HS256. */
    @Size(min = 32, message = "app.jwt.secret (biến môi trường JWT_SECRET) phải có ít nhất 32 ký tự")
    private String secret;

    /** Thời hạn access token, tính bằng giây. */
    private long accessTokenExpiration;

    /** Thời hạn refresh token, tính bằng giây. */
    private long refreshTokenExpiration;
}
