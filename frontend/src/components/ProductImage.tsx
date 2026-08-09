import { useState } from 'react';

/**
 * Ảnh sản phẩm có ảnh dự phòng.
 *
 * Dữ liệu catalog có thể thiếu ảnh, hoặc trỏ tới URL không tải được (ảnh demo, ảnh bị xóa khỏi
 * ổ đĩa). Khi đó trình duyệt vẽ icon "ảnh vỡ" mặc định trông rất luộm thuộm — thay bằng một
 * khối placeholder có thương hiệu để trang vẫn gọn gàng.
 */
export function ProductImage({
  src,
  alt,
  className = '',
}: {
  src: string | null | undefined;
  alt: string;
  className?: string;
}) {
  const [failed, setFailed] = useState(false);
  const showPlaceholder = !src || failed;

  if (showPlaceholder) {
    return (
      <div
        className={`flex h-full w-full flex-col items-center justify-center gap-1 bg-gradient-to-br from-gray-50 to-gray-100 ${className}`}
        role="img"
        aria-label={alt}
      >
        <span className="text-3xl opacity-30">🏸</span>
        <span className="px-2 text-center text-[10px] uppercase tracking-wide text-gray-400">
          Đang cập nhật ảnh
        </span>
      </div>
    );
  }

  return (
    <img
      src={src}
      alt={alt}
      loading="lazy"
      onError={() => setFailed(true)}
      className={`h-full w-full object-cover ${className}`}
    />
  );
}
