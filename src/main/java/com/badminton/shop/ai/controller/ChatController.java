package com.badminton.shop.ai.controller;

import com.badminton.shop.ai.dto.ChatAnswerResponse;
import com.badminton.shop.ai.dto.ChatMessageResponse;
import com.badminton.shop.ai.dto.ChatSessionResponse;
import com.badminton.shop.ai.dto.CreateSessionRequest;
import com.badminton.shop.ai.dto.SendMessageRequest;
import com.badminton.shop.ai.service.ChatService;
import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.common.dto.PageResponse;
import com.badminton.shop.common.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Khớp docs/API.md § 10. AI Chatbot.
 *
 * Tạo phiên và gửi tin nhắn cho phép khách vãng lai (🔓) — principal sẽ là null khi
 * request không kèm token. Đọc lịch sử bắt buộc đăng nhập (🔐, chặn ở SecurityConfig).
 */
@RestController
@RequestMapping("/api/v1/chat/sessions")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    private static Long userIdOrNull(UserPrincipal principal) {
        return principal == null ? null : principal.getId();
    }

    /** 🔓/🔐 Tạo phiên chat. Body tùy chọn; không truyền thì channel = WEB. */
    @PostMapping
    public ResponseEntity<ApiResponse<ChatSessionResponse>> createSession(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody(required = false) CreateSessionRequest request) {
        ChatSessionResponse response = chatService.createSession(
                userIdOrNull(principal), request == null ? null : request.channel());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    /** 🔓/🔐 Gửi câu hỏi, nhận câu trả lời tư vấn + danh sách sản phẩm gợi ý đã được kiểm chứng. */
    @PostMapping("/{sessionId}/messages")
    public ApiResponse<ChatAnswerResponse> sendMessage(@AuthenticationPrincipal UserPrincipal principal,
                                                        @PathVariable Long sessionId,
                                                        @Valid @RequestBody SendMessageRequest request) {
        return ApiResponse.ok(chatService.sendMessage(userIdOrNull(principal), sessionId, request.content()));
    }

    /** 🔐 Lịch sử hội thoại — chỉ chủ phiên đã đăng nhập. */
    @GetMapping("/{sessionId}/messages")
    public ApiResponse<PageResponse<ChatMessageResponse>> listMessages(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long sessionId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(chatService.listMessages(principal.getId(), sessionId, safePage, safeSize));
    }
}
