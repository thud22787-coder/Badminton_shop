/**
 * Validate phía client — khớp CHÍNH XÁC rule Bean Validation phía backend (xem các record
 * *Request trong src/main/java/.../dto) để người dùng thấy lỗi ngay, không chờ round-trip API.
 * Backend vẫn là nguồn sự thật cuối cùng — validate ở đây chỉ để UX tốt hơn.
 */

const PHONE_REGEX = /^[0-9+ ]{9,20}$/;
const SLUG_REGEX = /^[a-z0-9]+(-[a-z0-9]+)*$/;

export function isBlank(value: string): boolean {
  return value.trim().length === 0;
}

export function validateRequired(value: string, label: string): string | undefined {
  return isBlank(value) ? `${label} không được để trống` : undefined;
}

export function validateMaxLength(value: string, max: number, label: string): string | undefined {
  return value.length > max ? `${label} tối đa ${max} ký tự` : undefined;
}

export function validateEmail(value: string): string | undefined {
  if (isBlank(value)) return 'Email không được để trống';
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value) ? undefined : 'Email không đúng định dạng';
}

export function validatePassword(value: string): string | undefined {
  if (isBlank(value)) return 'Mật khẩu không được để trống';
  return value.length < 8 ? 'Mật khẩu phải có ít nhất 8 ký tự' : undefined;
}

/** required=true (VD: sổ địa chỉ) hoặc false (VD: hồ sơ, đăng ký — cho phép để trống). */
export function validatePhone(value: string, required: boolean): string | undefined {
  if (isBlank(value)) return required ? 'Số điện thoại không được để trống' : undefined;
  return PHONE_REGEX.test(value) ? undefined : 'Số điện thoại không hợp lệ (9-20 số, có thể có dấu +)';
}

export function validateSlug(value: string, max: number): string | undefined {
  if (isBlank(value)) return 'Slug không được để trống';
  if (value.length > max) return `Slug tối đa ${max} ký tự`;
  return SLUG_REGEX.test(value) ? undefined : 'Slug chỉ gồm chữ thường, số và dấu gạch ngang (VD: vot-cau-long-yonex)';
}

export function validateNonNegative(value: number | null | undefined, label: string): string | undefined {
  if (value === null || value === undefined || Number.isNaN(value)) return `${label} không được để trống`;
  return value < 0 ? `${label} không được âm` : undefined;
}

export function validateOptionalNonNegative(value: number | null | undefined, label: string): string | undefined {
  if (value === null || value === undefined) return undefined;
  if (Number.isNaN(value)) return `${label} không hợp lệ`;
  return value < 0 ? `${label} không được âm` : undefined;
}

export function validatePositiveInt(value: number, label: string): string | undefined {
  if (Number.isNaN(value)) return `${label} không hợp lệ`;
  return value < 1 ? `${label} phải lớn hơn 0` : undefined;
}

export function hasErrors(errors: Record<string, string | undefined>): boolean {
  return Object.values(errors).some(Boolean);
}
