package com.badminton.shop.ai.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

/** Bind từ application.yml: app.ai-service.* (xem ADR-006 — AI Service là service riêng). */
@Component
@ConfigurationProperties(prefix = "app.ai-service")
@Validated
@Getter
@Setter
public class AiServiceProperties {

    /** URL nội bộ của AI Service (Python/FastAPI). KHÔNG public ra internet. */
    @NotBlank(message = "app.ai-service.base-url không được để trống")
    private String baseUrl;

    @Positive
    private int connectTimeoutMs = 3000;

    /** Đọc lâu hơn nhiều vì AI Service còn phải retrieval + gọi LLM. */
    @Positive
    private int readTimeoutMs = 60000;

    /** Số tin nhắn gần nhất gửi kèm làm ngữ cảnh, để payload không phình theo phiên chat dài. */
    @Positive
    private int historyLimit = 20;
}
