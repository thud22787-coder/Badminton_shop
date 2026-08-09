interface PaginationProps {
  page: number; // 0-indexed, khớp backend
  totalPages: number;
  onChange: (page: number) => void;
}

export function Pagination({ page, totalPages, onChange }: PaginationProps) {
  if (totalPages <= 1) return null;

  return (
    <div className="flex items-center justify-center gap-2 py-6">
      <button
        className="rounded-lg border border-gray-300 px-3 py-1.5 text-sm disabled:opacity-40"
        disabled={page <= 0}
        onClick={() => onChange(page - 1)}
      >
        Trước
      </button>
      <span className="text-sm text-gray-600">
        Trang {page + 1} / {totalPages}
      </span>
      <button
        className="rounded-lg border border-gray-300 px-3 py-1.5 text-sm disabled:opacity-40"
        disabled={page >= totalPages - 1}
        onClick={() => onChange(page + 1)}
      >
        Sau
      </button>
    </div>
  );
}
