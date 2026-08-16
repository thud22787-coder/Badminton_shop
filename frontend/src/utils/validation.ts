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

// ---------------------------------------------------------------------------
// Quy tắc riêng của trang quản trị
// ---------------------------------------------------------------------------

/** Giới hạn ảnh — khớp LocalDiskStorageService phía backend (5MB, JPEG/PNG/WEBP). */
export const MAX_IMAGE_BYTES = 5 * 1024 * 1024;
const ALLOWED_IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/webp'];

/**
 * Kiểm tra file ảnh trước khi upload. Thuộc tính `accept` của input chỉ là gợi ý — người dùng
 * vẫn chọn được file bất kỳ qua mục "All files", nên phải kiểm lại ở đây thay vì để backend
 * từ chối sau khi đã tải xong cả file lên.
 */
export function validateImageFile(file: File): string | undefined {
  if (!ALLOWED_IMAGE_TYPES.includes(file.type)) {
    return 'Chỉ chấp nhận ảnh JPEG, PNG hoặc WEBP.';
  }
  if (file.size > MAX_IMAGE_BYTES) {
    const mb = (file.size / 1024 / 1024).toFixed(1);
    return `Ảnh ${mb}MB vượt quá giới hạn 5MB.`;
  }
  return undefined;
}

/** Giá khuyến mãi phải thấp hơn giá gốc thì mới có ý nghĩa (backend chỉ chặn số âm). */
export function validateSalePrice(
  basePrice: number,
  salePrice: number | null | undefined,
): string | undefined {
  const invalid = validateOptionalNonNegative(salePrice, 'Giá khuyến mãi');
  if (invalid) return invalid;
  if (salePrice === null || salePrice === undefined) return undefined;
  if (salePrice >= basePrice) return 'Giá khuyến mãi phải thấp hơn giá gốc';
  return undefined;
}

export interface AttributeRowErrors {
  /** Lỗi theo chỉ số dòng. */
  rows: Record<number, string>;
  /** Lỗi chung của cả bảng thuộc tính. */
  form?: string;
}

/**
 * Kiểm tra bảng thuộc tính key-value.
 *
 * Quan trọng nhất là chặn TRÙNG KEY: bảng `product_attributes` có UNIQUE (product_id, attr_key),
 * nên gửi 2 dòng cùng key sẽ làm backend đổ lỗi ràng buộc chứ không phải lỗi nghiệp vụ dễ hiểu.
 */
export function validateAttributeRows(rows: { key: string; value: string }[]): AttributeRowErrors {
  const errors: AttributeRowErrors = { rows: {} };
  const seen = new Map<string, number>();

  rows.forEach((row, index) => {
    const key = row.key.trim();
    const value = row.value.trim();

    // Dòng trống hoàn toàn được bỏ qua khi lưu, không tính là lỗi.
    if (!key && !value) return;

    if (!key) {
      errors.rows[index] = 'Thiếu tên thuộc tính';
      return;
    }
    if (!value) {
      errors.rows[index] = 'Thiếu giá trị';
      return;
    }
    if (key.length > 60) {
      errors.rows[index] = 'Tên thuộc tính tối đa 60 ký tự';
      return;
    }
    if (value.length > 255) {
      errors.rows[index] = 'Giá trị tối đa 255 ký tự';
      return;
    }

    const normalized = key.toLowerCase();
    const firstIndex = seen.get(normalized);
    if (firstIndex !== undefined) {
      errors.rows[index] = `Trùng thuộc tính "${key}" (đã khai ở dòng ${firstIndex + 1})`;
      return;
    }
    seen.set(normalized, index);
  });

  if (Object.keys(errors.rows).length > 0) {
    errors.form = 'Vui lòng sửa các dòng được đánh dấu trước khi lưu.';
  }
  return errors;
}
