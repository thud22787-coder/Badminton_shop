import type { ReactNode } from 'react';

type Tone = 'neutral' | 'sale' | 'new' | 'dark' | 'muted';

const TONE_CLASSES: Record<Tone, string> = {
  neutral: 'bg-ink-100 text-ink-700',
  sale: 'bg-brand-600 text-white',
  new: 'bg-volt-400 text-ink-900',
  dark: 'bg-ink-900 text-white',
  muted: 'bg-white/85 text-ink-700 backdrop-blur-sm',
};

/**
 * Nhãn nhỏ. Góc vuông + in hoa cho giống tem dán trên hàng thể thao,
 * khác hẳn kiểu "viên thuốc" bo tròn của giao diện quản trị thông thường.
 */
export function Badge({
  children,
  tone,
  className = '',
}: {
  children: ReactNode;
  tone?: Tone;
  className?: string;
}) {
  // KHÔNG đặt tone mặc định: nhiều chỗ (trạng thái đơn hàng, tồn kho) tự truyền màu qua
  // className. Nếu luôn áp màu của tone thì hai lớp nền cùng độ ưu tiên sẽ chọi nhau và
  // lớp nào thắng phụ thuộc thứ tự trong file CSS sinh ra — không đoán được.
  return (
    <span
      className={`inline-block rounded-sm px-1.5 py-0.5 text-[10px] font-bold uppercase tracking-wider ${
        tone ? TONE_CLASSES[tone] : ''
      } ${className}`}
    >
      {children}
    </span>
  );
}
