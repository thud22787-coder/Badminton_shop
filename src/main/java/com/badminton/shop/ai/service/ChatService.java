package com.badminton.shop.ai.service;

import com.badminton.shop.ai.client.AiServiceClient;
import com.badminton.shop.ai.client.dto.AiAnswerRequest;
import com.badminton.shop.ai.client.dto.AiAnswerResponse;
import com.badminton.shop.ai.config.AiServiceProperties;
import com.badminton.shop.ai.dto.ChatAnswerResponse;
import com.badminton.shop.ai.dto.ChatMessageResponse;
import com.badminton.shop.ai.dto.ChatSessionResponse;
import com.badminton.shop.ai.entity.ChatChannel;
import com.badminton.shop.ai.entity.ChatMessage;
import com.badminton.shop.ai.entity.ChatSession;
import com.badminton.shop.ai.entity.MessageRole;
import com.badminton.shop.ai.repository.ChatMessageRepository;
import com.badminton.shop.ai.repository.ChatSessionRepository;
import com.badminton.shop.catalog.entity.Product;
import com.badminton.shop.catalog.entity.ProductStatus;
import com.badminton.shop.catalog.mapper.ProductMapper;
import com.badminton.shop.catalog.repository.ProductRepository;
import com.badminton.shop.common.dto.PageResponse;
import com.badminton.shop.common.exception.AppException;
import com.badminton.shop.user.entity.User;
import com.badminton.shop.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Gateway chat AI (Phase 4) — xem ADR-006 và ARCHITECTURE.md § AI chatbot architecture.
 *
 * Trách nhiệm của Spring Boot ở đây CHỈ gồm:
 * 1. Quản lý phiên chat + lưu lịch sử hội thoại vào MySQL (chat_sessions, chat_messages).
 * 2. Forward câu hỏi kèm ngữ cảnh sang AI Service qua HTTP nội bộ.
 * 3. VALIDATE productId mà AI trả về — loại bỏ id không tồn tại hoặc sản phẩm đã ẩn,
 *    để model không thể "bịa" ra sản phẩm không bán.
 *
 * KHÔNG gọi Claude API, KHÔNG embedding, KHÔNG vector search ở tầng này.
 */
@Service
@RequiredArgsConstructor
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ProductMapper productMapper;
    private final AiServiceClient aiServiceClient;
    private final AiServiceProperties properties;

    /** userId null = khách vãng lai (chat_sessions.user_id cho phép NULL). */
    @Transactional
    public ChatSessionResponse createSession(Long userId, ChatChannel channel) {
        User user = userId == null ? null : userRepository.findById(userId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy người dùng"));

        ChatSession session = sessionRepository.save(ChatSession.builder()
                .user(user)
                .channel(channel == null ? ChatChannel.WEB : channel)
                .build());

        return ChatSessionResponse.from(session);
    }

    @Transactional
    public ChatAnswerResponse sendMessage(Long userId, Long sessionId, String content) {
        ChatSession session = findAccessibleSessionOrThrow(userId, sessionId);

        // Lấy ngữ cảnh TRƯỚC khi lưu tin nhắn mới, để câu hỏi hiện tại không bị lặp
        // vừa trong history vừa trong field message.
        List<AiAnswerRequest.HistoryTurn> history = recentHistory(sessionId);

        messageRepository.save(ChatMessage.builder()
                .session(session)
                .role(MessageRole.USER)
                .content(content)
                .build());

        AiAnswerResponse aiResponse = aiServiceClient.answer(
                new AiAnswerRequest(sessionId, content, history));

        List<Product> products = resolveRecommendedProducts(aiResponse.productIds(), sessionId);
        List<Long> validProductIds = products.stream().map(Product::getId).toList();

        messageRepository.save(ChatMessage.builder()
                .session(session)
                .role(MessageRole.ASSISTANT)
                .content(aiResponse.answer())
                .retrievedProductIds(validProductIds.isEmpty() ? null : validProductIds)
                .tokenUsage(aiResponse.tokenUsage())
                .build());

        return new ChatAnswerResponse(
                MessageRole.ASSISTANT,
                aiResponse.answer(),
                products.stream().map(productMapper::toSummary).toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<ChatMessageResponse> listMessages(Long userId, Long sessionId, int page, int size) {
        requireOwnedSession(userId, sessionId);

        Page<ChatMessage> result = messageRepository.findBySessionIdOrderByCreatedAtAsc(
                sessionId, PageRequest.of(page, size));
        return PageResponse.from(result.map(ChatMessageResponse::from));
    }

    /**
     * Đối chiếu id AI trả về với DB thật.
     *
     * Bỏ qua id không tồn tại hoặc sản phẩm đã ẩn, và GIỮ NGUYÊN THỨ TỰ xếp hạng của AI
     * (findAllById không đảm bảo thứ tự). Không ném lỗi khi AI trả về id rác — chỉ log,
     * vì câu trả lời văn bản vẫn có giá trị với người dùng.
     */
    private List<Product> resolveRecommendedProducts(List<Long> productIds, Long sessionId) {
        if (productIds == null || productIds.isEmpty()) {
            return List.of();
        }

        Map<Long, Product> byId = productRepository.findAllById(productIds).stream()
                .filter(product -> product.getStatus() != ProductStatus.HIDDEN)
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<Product> ordered = new ArrayList<>();
        for (Long id : productIds) {
            Product product = byId.get(id);
            if (product != null) {
                ordered.add(product);
            }
        }

        if (ordered.size() != productIds.size()) {
            log.warn("AI Service trả về {} productId nhưng chỉ {} id hợp lệ (còn bán), sessionId={}",
                    productIds.size(), ordered.size(), sessionId);
        }
        return ordered;
    }

    /** N lượt gần nhất, đảo lại thành thứ tự thời gian tăng dần cho AI Service dễ đọc. */
    private List<AiAnswerRequest.HistoryTurn> recentHistory(Long sessionId) {
        List<ChatMessage> newestFirst = messageRepository.findBySessionIdOrderByCreatedAtDesc(
                sessionId, PageRequest.of(0, properties.getHistoryLimit()));

        List<ChatMessage> oldestFirst = new ArrayList<>(newestFirst);
        Collections.reverse(oldestFirst);

        return oldestFirst.stream()
                .map(message -> new AiAnswerRequest.HistoryTurn(
                        message.getRole().name(), message.getContent()))
                .toList();
    }

    /**
     * Quy tắc truy cập phiên chat:
     * - Phiên của khách vãng lai (user_id NULL): ai cũng gửi tiếp tin nhắn được — không có
     *   chủ sở hữu để đối chiếu. Đây là hạn chế đã biết của thiết kế cho phép chat ẩn danh
     *   (id phiên là số tuần tự nên đoán được); đọc lại lịch sử thì bị chặn ở tầng
     *   SecurityConfig + kiểm tra bên dưới.
     * - Phiên của user đã đăng nhập: chỉ chính chủ. Trả 404 thay vì 403 để không lộ
     *   sự tồn tại của phiên người khác.
     */
    private ChatSession findAccessibleSessionOrThrow(Long userId, Long sessionId) {
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy phiên chat"));

        Long ownerId = session.getUser() == null ? null : session.getUser().getId();
        if (ownerId != null && !ownerId.equals(userId)) {
            throw AppException.notFound("Không tìm thấy phiên chat");
        }
        return session;
    }

    /** Lịch sử của phiên ẩn danh không có chủ để xác thực -> không cho đọc lại. */
    private ChatSession requireOwnedSession(Long userId, Long sessionId) {
        ChatSession session = findAccessibleSessionOrThrow(userId, sessionId);
        if (session.getUser() == null) {
            throw AppException.notFound("Không tìm thấy phiên chat");
        }
        return session;
    }
}
