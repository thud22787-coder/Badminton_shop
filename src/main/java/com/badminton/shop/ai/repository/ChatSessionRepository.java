package com.badminton.shop.ai.repository;

import com.badminton.shop.ai.entity.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {
}
