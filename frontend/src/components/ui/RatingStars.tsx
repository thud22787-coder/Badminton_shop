export function RatingStars({ value, count }: { value: number; count?: number }) {
  const rounded = Math.round(value);
  return (
    <span className="inline-flex items-center gap-1 text-sm">
      <span className="text-amber-500">
        {'★'.repeat(rounded)}
        <span className="text-ink-200">{'★'.repeat(5 - rounded)}</span>
      </span>
      <span className="text-ink-400">
        {value.toFixed(1)}
        {count !== undefined ? ` (${count})` : ''}
      </span>
    </span>
  );
}
