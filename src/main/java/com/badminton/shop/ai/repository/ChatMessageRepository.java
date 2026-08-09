package com.badminton.shop.ai.repository;

import com.badminton.shop.ai.entity.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /** Lịch sử hội thoại theo thứ tự thời gian tăng dần (đọc từ trên xuống như chat). */
    Page<ChatMessage> findBySessionIdOrderByCreatedAtAsc(Long sessionId, Pageable pageable);

    /**
     * N tin nhắn gần nhất, dùng làm ngữ cảnh gửi sang AI Service.
     * Trả về thứ tự MỚI NHẤT TRƯỚC — người gọi phải đảo lại trước khi gửi đi.
     */
    List<ChatMessage> findBySessionIdOrderByCreatedAtDesc(Long sessionId, Pageable pageable);
}
