/**
 * Kiểu dữ liệu khớp 1-1 với DTO backend (docs/API.md). Khi backend đổi DTO, sửa ở đây trước
 * rồi để TypeScript báo lỗi những chỗ dùng sai — không đoán field.
 */

// ===== Envelope chung =====

export interface ApiResponse<T> {
  success: boolean;
  data: T | null;
  error: ErrorBody | null;
  timestamp: string;
}

export interface ErrorBody {
  code: string;
  message: string;
  details?: { field: string; message: string }[];
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

// ===== Auth =====

export interface RegisterRequest {
  email: string;
  password: string;
  fullName: string;
  phone?: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export type Role = 'CUSTOMER' | 'STAFF' | 'ADMIN';

export interface UserSummaryResponse {
  id: number;
  email: string;
  fullName: string;
  role: Role;
}

export interface AuthResponse {
  user: UserSummaryResponse;
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
}

export interface TokenPairResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
}

// ===== User & Address =====

export interface UserProfileResponse {
  id: number;
  email: string;
  fullName: string;
  phone: string | null;
}

export interface UpdateProfileRequest {
  fullName: string;
  phone?: string;
}

export interface AddressRequest {
  recipientName: string;
  phone: string;
  province: string;
  district: string;
  ward: string;
  street: string;
  isDefault: boolean;
}

export interface AddressResponse extends AddressRequest {
  id: number;
}

// ===== Catalog =====

export type ProductStatus = 'ACTIVE' | 'HIDDEN' | 'OUT_OF_STOCK';

export interface BrandRef {
  id: number;
  name: string;
  slug: string;
}

export interface BrandResponse extends BrandRef {
  logoUrl: string | null;
  description: string | null;
}

export interface CategoryRef {
  id: number;
  name: string;
  slug: string;
}

export interface CategoryResponse extends CategoryRef {
  children: CategoryResponse[];
}

export interface ProductSummaryResponse {
  id: number;
  name: string;
  slug: string;
  brand: BrandRef;
  basePrice: number;
  salePrice: number | null;
  ratingAvg: number;
  ratingCount: number;
  primaryImage: string | null;
  status: ProductStatus;
}

export interface ProductAttributeResponse {
  key: string;
  value: string;
}

export interface ProductVariantResponse {
  id: number;
  sku: string;
  variantName: string;
  price: number;
  stockQuantity: number;
}

export interface ProductImageResponse {
  id: number;
  url: string;
  isPrimary: boolean;
  sortOrder: number;
}

export interface ProductDetailResponse {
  id: number;
  name: string;
  slug: string;
  description: string | null;
  brand: BrandRef;
  category: CategoryRef;
  basePrice: number;
  salePrice: number | null;
  ratingAvg: number;
  ratingCount: number;
  status: ProductStatus;
  attributes: ProductAttributeResponse[];
  variants: ProductVariantResponse[];
  images: ProductImageResponse[];
}

// ===== Cart =====

export interface CartItemResponse {
  id: number;
  variantId: number;
  productName: string;
  variantName: string;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
  image: string | null;
  stockQuantity: number;
}

export interface CartResponse {
  id: number;
  items: CartItemResponse[];
  subtotal: number;
  itemCount: number;
}

export interface AddCartItemRequest {
  variantId: number;
  quantity: number;
}

export interface UpdateCartItemRequest {
  quantity: number;
}

// ===== Orders & Payments =====

export type OrderStatus =
  | 'PENDING'
  | 'PAID'
  | 'SHIPPING'
  | 'DELIVERED'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'REFUNDED';

export type PaymentMethod = 'COD' | 'VNPAY' | 'MOMO' | 'BANK_TRANSFER';
export type PaymentStatus = 'PENDING' | 'SUCCESS' | 'FAILED' | 'REFUNDED';

export interface CheckoutRequest {
  addressId: number;
  paymentMethod: PaymentMethod;
  note?: string;
}

export interface OrderItemResponse {
  productName: string;
  variantName: string;
  sku: string;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
}

export interface ShippingAddressResponse {
  recipientName: string;
  phone: string;
  province: string;
  district: string;
  ward: string;
  street: string;
}

export interface PaymentInfoResponse {
  method: PaymentMethod;
  status: PaymentStatus;
  paymentUrl: string | null;
}

export interface OrderDetailResponse {
  id: number;
  orderCode: string;
  status: OrderStatus;
  subtotalAmount: number;
  shippingFee: number;
  totalAmount: number;
  items: OrderItemResponse[];
  shippingAddress: ShippingAddressResponse;
  payment: PaymentInfoResponse | null;
  createdAt: string;
}

export interface OrderSummaryResponse {
  id: number;
  orderCode: string;
  status: OrderStatus;
  totalAmount: number;
  itemCount: number;
  createdAt: string;
}

// ===== Reviews =====

export interface ReviewRequest {
  rating: number;
  comment?: string;
}

export interface ReviewResponse {
  id: number;
  userId: number;
  userFullName: string;
  rating: number;
  comment: string | null;
  createdAt: string;
}

// ===== Admin: Orders =====

export interface AdminOrderSummaryResponse {
  id: number;
  orderCode: string;
  status: OrderStatus;
  customerEmail: string;
  customerName: string;
  totalAmount: number;
  itemCount: number;
  createdAt: string;
}

export interface AdminPaymentResponse {
  id: number;
  method: PaymentMethod;
  status: PaymentStatus;
  amount: number;
  transactionId: string | null;
  paidAt: string | null;
  createdAt: string;
}

export interface AdminOrderDetailResponse {
  id: number;
  orderCode: string;
  status: OrderStatus;
  customerId: number;
  customerEmail: string;
  customerName: string;
  subtotalAmount: number;
  shippingFee: number;
  totalAmount: number;
  note: string | null;
  items: OrderItemResponse[];
  shippingAddress: ShippingAddressResponse;
  payments: AdminPaymentResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface UpdateOrderStatusRequest {
  status: OrderStatus;
}

// ===== Admin: Inventory =====

export interface InventoryItemResponse {
  variantId: number;
  sku: string;
  variantName: string;
  productId: number;
  productName: string;
  stockQuantity: number;
  lowStock: boolean;
}

export interface AdjustStockRequest {
  delta: number;
  reason?: string;
}

// ===== Admin: Products / Brands / Categories =====

export interface AdminProductRequest {
  name: string;
  slug: string;
  description?: string;
  brandId: number;
  categoryId: number;
  basePrice: number;
  salePrice?: number | null;
  status: ProductStatus;
}

export interface AdminProductSummaryResponse {
  id: number;
  name: string;
  slug: string;
  brandName: string;
  categoryName: string;
  basePrice: number;
  salePrice: number | null;
  status: ProductStatus;
  variantCount: number;
  totalStock: number;
  updatedAt: string;
}

export interface AdminVariantRequest {
  sku: string;
  variantName: string;
  priceOverride?: number | null;
  stockQuantity: number;
}

export interface AdminAttributesRequest {
  attributes: Record<string, string>;
}

export interface AdminProductImageRequest {
  url: string;
  sortOrder: number;
  isPrimary: boolean;
}

export interface AdminBrandRequest {
  name: string;
  slug: string;
  logoUrl?: string | null;
  description?: string | null;
}

export interface AdminCategoryRequest {
  name: string;
  slug: string;
  parentId?: number | null;
  sortOrder: number;
}

// ===== Admin: Users =====

export interface AdminUserResponse {
  id: number;
  email: string;
  fullName: string;
  phone: string | null;
  role: Role;
  active: boolean;
  orderCount: number | null;
  createdAt: string;
}

export interface UpdateUserRoleRequest {
  role: Role;
}

export interface UpdateUserStatusRequest {
  active: boolean;
}

// ===== Admin: Dashboard =====

export interface DashboardSummaryResponse {
  from: string;
  to: string;
  revenue: number;
  paidOrderCount: number;
  orderCountByStatus: Record<OrderStatus, number>;
  lowStockVariantCount: number;
}

export interface TopProductResponse {
  productId: number;
  productName: string;
  quantitySold: number;
  revenue: number;
}

// ===== Media =====

export interface UploadResponse {
  key: string;
  url: string;
}

// ===== AI Chat =====

export type ChatChannel = 'WEB' | 'MOBILE';
export type MessageRole = 'USER' | 'ASSISTANT' | 'SYSTEM';

export interface CreateSessionRequest {
  channel?: ChatChannel;
}

export interface ChatSessionResponse {
  sessionId: number;
  channel: ChatChannel;
  createdAt: string;
}

export interface SendMessageRequest {
  content: string;
}

export interface ChatAnswerResponse {
  role: MessageRole;
  content: string;
  recommendedProducts: ProductSummaryResponse[];
}

export interface ChatMessageResponse {
  id: number;
  role: MessageRole;
  content: string;
  retrievedProductIds: number[] | null;
  createdAt: string;
}
