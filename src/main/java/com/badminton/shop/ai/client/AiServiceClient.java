package com.badminton.shop.ai.client;

import com.badminton.shop.ai.client.dto.AiAnswerRequest;
import com.badminton.shop.ai.client.dto.AiAnswerResponse;
import com.badminton.shop.ai.config.AiServiceProperties;
import com.badminton.shop.common.exception.AppException;
import com.badminton.shop.common.exception.ErrorCode;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Cầu nối HTTP nội bộ sang AI Service (Python/FastAPI) — xem ADR-006.
 *
 * Spring Boot KHÔNG gọi Claude API và KHÔNG chạy embedding/vector search: toàn bộ logic
 * RAG và API key của LLM nằm ở AI Service. Class này chỉ forward request và bọc lỗi.
 */
@Component
@RequiredArgsConstructor
public class AiServiceClient {

    private static final Logger log = LoggerFactory.getLogger(AiServiceClient.class);

    private static final String ANSWER_PATH = "/api/v1/rag/answer";

    private final AiServiceProperties properties;
    private RestClient restClient;

    @PostConstruct
    void init() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.getConnectTimeoutMs());
        // Timeout đọc phải rộng: AI Service còn retrieval + gọi LLM mới trả lời được.
        factory.setReadTimeout(properties.getReadTimeoutMs());

        restClient = RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(factory)
                .build();
    }

    /**
     * Hỏi AI Service. Mọi lỗi mạng/lỗi phía AI Service đều quy về SERVICE_UNAVAILABLE (503)
     * để client phân biệt được "trợ lý tạm thời không dùng được" với lỗi hệ thống thật (500).
     */
    public AiAnswerResponse answer(AiAnswerRequest request) {
        try {
            AiAnswerResponse response = restClient.post()
                    .uri(ANSWER_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(AiAnswerResponse.class);

            if (response == null || response.answer() == null || response.answer().isBlank()) {
                log.error("AI Service trả về body rỗng hoặc thiếu answer, sessionId={}", request.sessionId());
                throw new AppException(ErrorCode.SERVICE_UNAVAILABLE,
                        "Trợ lý AI trả về kết quả không hợp lệ, vui lòng thử lại sau");
            }
            return response;

        } catch (RestClientException ex) {
            // Bao gồm cả timeout, connection refused (AI Service chưa chạy), và lỗi 4xx/5xx từ AI Service.
            log.error("Không gọi được AI Service tại {}{}, sessionId={}",
                    properties.getBaseUrl(), ANSWER_PATH, request.sessionId(), ex);
            throw new AppException(ErrorCode.SERVICE_UNAVAILABLE,
                    "Trợ lý AI hiện không phản hồi, vui lòng thử lại sau");
        }
    }
}
