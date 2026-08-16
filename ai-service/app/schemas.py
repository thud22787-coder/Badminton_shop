"""
Hợp đồng HTTP với gateway Spring Boot.

PHẢI khớp chính xác com.badminton.shop.ai.client.dto.AiAnswerRequest/AiAnswerResponse —
tên field ở đây là camelCase vì Java gửi/nhận camelCase (ADR-018).
"""
from typing import List, Optional

from pydantic import BaseModel, Field


class HistoryTurn(BaseModel):
    # Java gửi MessageRole.name() -> "USER" hoặc "ASSISTANT".
    role: str
    content: str


class AnswerRequest(BaseModel):
    sessionId: Optional[int] = None
    message: str
    history: List[HistoryTurn] = Field(default_factory=list)


class AnswerResponse(BaseModel):
    answer: str
    productIds: List[int] = Field(default_factory=list)
    # Gateway lưu vào chat_messages.token_usage; None khi chạy mock.
    tokenUsage: Optional[int] = None
