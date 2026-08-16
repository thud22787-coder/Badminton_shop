import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { useChat } from '../hooks/useChat';
import { formatCurrency } from '../utils/format';
import { ProductImage } from './ProductImage';
import type { ProductSummaryResponse } from '../types/api';

const SUGGESTIONS = [
  'Mình mới tập chơi, nên mua vợt nào?',
  'Có giày cầu lông size 42 không?',
  'Vợt tấn công tầm 2 triệu',
  'Quả cầu nào bền để tập luyện?',
];

export function ChatWidget() {
  const [open, setOpen] = useState(false);
  const [draft, setDraft] = useState('');
  const { messages, isSending, error, send, reset } = useChat();
  const scrollRef = useRef<HTMLDivElement>(null);

  // Luôn cuộn xuống tin mới nhất, kể cả khi câu trả lời dài.
  useEffect(() => {
    scrollRef.current?.scrollTo({ top: scrollRef.current.scrollHeight, behavior: 'smooth' });
  }, [messages, isSending]);

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    send(draft);
    setDraft('');
  }

  if (!open) {
    return (
      <button
        onClick={() => setOpen(true)}
        aria-label="Mở trợ lý tư vấn"
        className="fixed bottom-5 right-5 z-40 flex h-14 w-14 items-center justify-center rounded-full bg-brand-600 text-2xl text-white shadow-lg transition-transform hover:scale-105 hover:bg-brand-700"
      >
        💬
      </button>
    );
  }

  return (
    <div className="fixed bottom-5 right-5 z-40 flex h-[min(600px,80vh)] w-[min(400px,calc(100vw-2.5rem))] flex-col overflow-hidden rounded-2xl border border-gray-200 bg-white shadow-2xl">
      <header className="flex items-center justify-between bg-brand-600 px-4 py-3 text-white">
        <div>
          <p className="text-sm font-semibold">Trợ lý Badminton Shop</p>
          <p className="text-xs text-brand-100">Tư vấn chọn vợt, giày, phụ kiện</p>
        </div>
        <div className="flex items-center gap-1">
          <button
            onClick={reset}
            title="Bắt đầu cuộc trò chuyện mới"
            className="rounded p-1.5 text-sm hover:bg-white/15"
          >
            ↻
          </button>
          <button
            onClick={() => setOpen(false)}
            aria-label="Đóng"
            className="rounded p-1.5 text-lg leading-none hover:bg-white/15"
          >
            ✕
          </button>
        </div>
      </header>

      <div ref={scrollRef} className="flex-1 space-y-3 overflow-y-auto bg-gray-50 p-3">
        {messages.map((message) => (
          <div key={message.id}>
            <div
              className={`max-w-[85%] whitespace-pre-wrap rounded-2xl px-3 py-2 text-sm ${
                message.role === 'USER'
                  ? 'ml-auto rounded-br-sm bg-brand-600 text-white'
                  : 'rounded-bl-sm border border-gray-200 bg-white text-gray-800'
              }`}
            >
              {message.content}
            </div>

            {message.products && message.products.length > 0 && (
              <div className="mt-2 space-y-2">
                {message.products.map((product) => (
                  <ChatProductCard key={product.id} product={product} onNavigate={() => setOpen(false)} />
                ))}
              </div>
            )}
          </div>
        ))}

        {isSending && (
          <div className="w-fit rounded-2xl rounded-bl-sm border border-gray-200 bg-white px-3 py-2">
            <span className="flex gap-1">
              {[0, 150, 300].map((delay) => (
                <span
                  key={delay}
                  className="h-1.5 w-1.5 animate-bounce rounded-full bg-gray-400"
                  style={{ animationDelay: `${delay}ms` }}
                />
              ))}
            </span>
          </div>
        )}

        {error && (
          <p className="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-800">
            {error}
          </p>
        )}

        {/* Gợi ý chỉ hiện lúc chưa hỏi gì — sau đó chiếm chỗ vô ích. */}
        {messages.length === 1 && !isSending && (
          <div className="flex flex-wrap gap-1.5 pt-1">
            {SUGGESTIONS.map((suggestion) => (
              <button
                key={suggestion}
                onClick={() => send(suggestion)}
                className="rounded-full border border-brand-200 bg-white px-2.5 py-1 text-xs text-brand-700 hover:bg-brand-50"
              >
                {suggestion}
              </button>
            ))}
          </div>
        )}
      </div>

      <form onSubmit={handleSubmit} className="flex gap-2 border-t border-gray-200 p-3">
        <input
          value={draft}
          onChange={(e) => setDraft(e.target.value)}
          placeholder="Nhập câu hỏi của bạn..."
          maxLength={2000}
          disabled={isSending}
          className="flex-1 rounded-lg border border-gray-300 px-3 py-2 text-sm outline-none focus:ring-2 focus:ring-brand-500 disabled:bg-gray-50"
        />
        <button
          type="submit"
          disabled={isSending || !draft.trim()}
          className="rounded-lg bg-brand-600 px-4 text-sm font-medium text-white hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-50"
        >
          Gửi
        </button>
      </form>
    </div>
  );
}

function ChatProductCard({
  product,
  onNavigate,
}: {
  product: ProductSummaryResponse;
  onNavigate: () => void;
}) {
  const price = product.salePrice ?? product.basePrice;

  return (
    <Link
      to={`/products/${product.slug}`}
      onClick={onNavigate}
      className="flex gap-2 rounded-xl border border-gray-200 bg-white p-2 transition-colors hover:border-brand-300"
    >
      <div className="h-14 w-14 shrink-0 overflow-hidden rounded-lg bg-gray-100">
        <ProductImage src={product.primaryImage} alt={product.name} />
      </div>
      <div className="min-w-0 flex-1">
        <p className="truncate text-xs font-medium text-gray-900">{product.name}</p>
        <p className="text-xs text-gray-400">{product.brand.name}</p>
        <p className="text-sm font-semibold text-brand-600">{formatCurrency(price)}</p>
      </div>
    </Link>
  );
}
