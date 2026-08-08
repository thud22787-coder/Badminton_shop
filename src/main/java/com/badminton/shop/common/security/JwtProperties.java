package com.badminton.shop.common.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Bind từ application.yml: app.jwt.* */
@Component
@ConfigurationProperties(prefix = "app.jwt")
@Getter
@Setter
public class JwtProperties {

    /** Khóa ký HMAC — tối thiểu 32 bytes (256 bit) cho HS256. */
    private String secret;

    /** Thời hạn access token, tính bằng giây. */
    private long accessTokenExpiration;

    /** Thời hạn refresh token, tính bằng giây. */
    private long refreshTokenExpiration;
}
