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
        className="group fixed bottom-5 right-5 z-40 flex items-center gap-2 rounded-full bg-brand-600 py-3.5 pl-4 pr-5 text-white shadow-card-hover transition-all hover:bg-brand-500 hover:shadow-lg active:scale-95"
      >
        <span className="text-xl leading-none">💬</span>
        <span className="font-display text-sm font-bold uppercase tracking-wide">Tư vấn</span>
      </button>
    );
  }

  return (
    <div className="fixed bottom-5 right-5 z-40 flex h-[min(600px,80vh)] w-[min(400px,calc(100vw-2.5rem))] animate-slide-up flex-col overflow-hidden rounded-lg border border-ink-200 bg-white shadow-card-hover">
      <header className="flex items-center justify-between bg-ink-900 bg-court-lines px-4 py-3 text-white">
        <div className="flex items-center gap-2.5">
          <span className="flex h-9 w-9 items-center justify-center rounded-full bg-brand-600 text-lg">
            🏸
          </span>
          <div>
            <p className="font-display text-base font-bold uppercase leading-tight">
              Trợ lý Badminton Shop
            </p>
            <p className="flex items-center gap-1.5 text-[11px] text-ink-200">
              <span className="inline-block h-1.5 w-1.5 rounded-full bg-volt-400" />
              Tư vấn vợt, giày, phụ kiện
            </p>
          </div>
        </div>
        <div className="flex items-center gap-1">
          <button
            onClick={reset}
            title="Bắt đầu cuộc trò chuyện mới"
            className="rounded p-1.5 text-sm transition-colors hover:bg-white/15"
          >
            ↻
          </button>
          <button
            onClick={() => setOpen(false)}
            aria-label="Đóng"
            className="rounded p-1.5 text-lg leading-none transition-colors hover:bg-white/15"
          >
            ✕
          </button>
        </div>
      </header>

      <div ref={scrollRef} className="scrollbar-thin flex-1 space-y-3 overflow-y-auto bg-ink-50 p-3">
        {messages.map((message) => (
          <div key={message.id}>
            <div
              className={`max-w-[85%] whitespace-pre-wrap rounded-lg px-3.5 py-2.5 text-sm leading-relaxed ${
                message.role === 'USER'
                  ? 'ml-auto rounded-br-sm bg-brand-600 text-white'
                  : 'rounded-bl-sm border border-ink-100 bg-white text-ink-800 shadow-sm'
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
          <div className="w-fit rounded-lg rounded-bl-sm border border-ink-100 bg-white px-3.5 py-3 shadow-sm">
            <span className="flex gap-1">
              {[0, 150, 300].map((delay) => (
                <span
                  key={delay}
                  className="h-1.5 w-1.5 animate-bounce rounded-full bg-brand-500"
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
                className="rounded-md border border-brand-200 bg-white px-2.5 py-1.5 text-xs font-medium text-brand-700 transition-colors hover:border-brand-500 hover:bg-brand-50"
              >
                {suggestion}
              </button>
            ))}
          </div>
        )}
      </div>

      <form onSubmit={handleSubmit} className="flex gap-2 border-t border-ink-100 bg-white p-3">
        <input
          value={draft}
          onChange={(e) => setDraft(e.target.value)}
          placeholder="Nhập câu hỏi của bạn..."
          maxLength={2000}
          disabled={isSending}
          className="field flex-1 disabled:bg-ink-50"
        />
        <button
          type="submit"
          disabled={isSending || !draft.trim()}
          className="rounded-md bg-brand-600 px-4 font-display text-sm font-bold uppercase tracking-wide text-white transition-colors hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-50"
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
      className="flex gap-2 rounded-lg border border-ink-100 bg-white p-2 transition-all hover:-translate-y-0.5 hover:border-brand-500 hover:shadow-card"
    >
      <div className="h-14 w-14 shrink-0 overflow-hidden rounded-lg bg-ink-100">
        <ProductImage src={product.primaryImage} alt={product.name} />
      </div>
      <div className="min-w-0 flex-1">
        <p className="label-xs text-brand-600">{product.brand.name}</p>
        <p className="truncate text-xs font-medium text-ink-900">{product.name}</p>
        <p className="font-display text-base font-bold text-ink-900">{formatCurrency(price)}</p>
      </div>
    </Link>
  );
}
