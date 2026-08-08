-- =====================================================================
-- V6 — AI Chatbot (giai đoạn 2): chat_sessions, chat_messages
-- Tạo sẵn để không phải refactor khi tích hợp RAG.
-- Embedding KHÔNG lưu ở MySQL — dùng Vector DB (Qdrant / pgvector).
-- =====================================================================

CREATE TABLE chat_sessions (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NULL COMMENT 'NULL = khách vãng lai chưa đăng nhập',
    channel     ENUM('WEB','MOBILE') NOT NULL DEFAULT 'WEB',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_chat_sessions_user (user_id),
    CONSTRAINT fk_chat_sessions_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE chat_messages (
    id                    BIGINT    NOT NULL AUTO_INCREMENT,
    session_id            BIGINT    NOT NULL,
    role                  ENUM('USER','ASSISTANT','SYSTEM') NOT NULL,
    content               TEXT      NOT NULL,
    retrieved_product_ids JSON      NULL COMMENT 'id sản phẩm RAG truy hồi cho câu trả lời',
    token_usage           INT       NULL COMMENT 'tuỳ chọn: theo dõi chi phí LLM',
    created_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_chat_messages_session (session_id, created_at),
    CONSTRAINT fk_chat_messages_session FOREIGN KEY (session_id)
        REFERENCES chat_sessions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
