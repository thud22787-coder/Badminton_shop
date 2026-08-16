import { useCallback, useRef, useState } from 'react';
import { chatApi } from '../api/chat';
import { extractErrorMessage } from '../api/client';
import type { ProductSummaryResponse } from '../types/api';

export interface ChatBubble {
  id: string;
  role: 'USER' | 'ASSISTANT';
  content: string;
  products?: ProductSummaryResponse[];
}

const GREETING: ChatBubble = {
  id: 'greeting',
  role: 'ASSISTANT',
  content:
    'Chào bạn! Mình là trợ lý của Badminton Shop. Bạn đang tìm vợt, giày, quả cầu hay phụ kiện nào ạ?',
};

/**
 * Trạng thái hội thoại cho widget chat.
 *
 * Phiên được tạo LƯỜI (lazy) ở lần gửi đầu tiên, không tạo lúc mở widget — tránh đẻ ra hàng
 * loạt phiên rỗng trong DB mỗi lần khách bấm mở rồi đóng ngay.
 */
export function useChat() {
  const [messages, setMessages] = useState<ChatBubble[]>([GREETING]);
  const [isSending, setIsSending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const sessionIdRef = useRef<number | null>(null);

  const send = useCallback(async (text: string) => {
    const content = text.trim();
    if (!content || isSending) return;

    setError(null);
    setIsSending(true);
    setMessages((prev) => [
      ...prev,
      { id: `u-${Date.now()}`, role: 'USER', content },
    ]);

    try {
      if (sessionIdRef.current === null) {
        const session = await chatApi.createSession({ channel: 'WEB' });
        sessionIdRef.current = session.sessionId;
      }

      const answer = await chatApi.sendMessage(sessionIdRef.current, { content });
      setMessages((prev) => [
        ...prev,
        {
          id: `a-${Date.now()}`,
          role: 'ASSISTANT',
          content: answer.content,
          products: answer.recommendedProducts,
        },
      ]);
    } catch (err) {
      // Gateway quy mọi sự cố phía AI về 503 -> hiện thông báo tạm thời, không phải "lỗi hệ thống".
      setError(extractErrorMessage(err));
    } finally {
      setIsSending(false);
    }
  }, [isSending]);

  const reset = useCallback(() => {
    sessionIdRef.current = null;
    setMessages([GREETING]);
    setError(null);
  }, []);

  return { messages, isSending, error, send, reset };
}
