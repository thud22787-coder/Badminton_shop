package com.badminton.shop.payment.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Bind từ application.yml: app.vnpay.* — lấy từ tài khoản merchant sandbox VNPay. */
@Component
@ConfigurationProperties(prefix = "app.vnpay")
@Getter
@Setter
public class VNPayProperties {

    /** Mã website (Terminal ID) do VNPay cấp. */
    private String tmnCode;

    /** Chuỗi bí mật dùng ký HMAC-SHA512 — KHÔNG được lộ ra client. */
    private String hashSecret;

    /** URL cổng thanh toán sandbox/production của VNPay. */
    private String payUrl;

    /** URL backend nhận redirect người dùng sau khi thanh toán (vnp_ReturnUrl). */
    private String returnUrl;

    /**
     * URL nhận IPN — cấu hình phía merchant portal của VNPay, không gửi kèm request
     * thanh toán. Giữ lại đây chỉ để tài liệu hóa / log, không dùng khi build URL.
     */
    private String ipnUrl;
}
