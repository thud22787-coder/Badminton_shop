import { forwardRef, type InputHTMLAttributes } from 'react';

interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
  label?: string;
  error?: string;
}

export const Input = forwardRef<HTMLInputElement, InputProps>(function Input(
  { label, error, className = '', id, ...rest },
  ref,
) {
  return (
    <div className="flex flex-col gap-1">
      {label && (
        <label htmlFor={id} className="label-xs text-ink-600">
          {label}
        </label>
      )}
      <input
        ref={ref}
        id={id}
        className={`rounded-md border px-3 py-2 text-sm text-ink-800 outline-none transition-colors focus:ring-2 ${
          error
            ? 'border-red-400 focus:border-red-500 focus:ring-red-500/25'
            : 'border-ink-200 focus:border-brand-500 focus:ring-brand-500/25'
        } ${className}`}
        {...rest}
      />
      {error && <p className="text-xs font-medium text-red-600">{error}</p>}
    </div>
  );
});
