package com.badminton.shop.order.service;

import com.badminton.shop.cart.entity.Cart;
import com.badminton.shop.cart.entity.CartItem;
import com.badminton.shop.cart.repository.CartRepository;
import com.badminton.shop.catalog.entity.ProductStatus;
import com.badminton.shop.catalog.entity.ProductVariant;
import com.badminton.shop.catalog.repository.ProductVariantRepository;
import com.badminton.shop.catalog.util.PriceCalculator;
import com.badminton.shop.common.dto.PageResponse;
import com.badminton.shop.common.exception.AppException;
import com.badminton.shop.order.dto.CheckoutRequest;
import com.badminton.shop.order.dto.OrderDetailResponse;
import com.badminton.shop.order.dto.OrderSummaryResponse;
import com.badminton.shop.order.entity.Order;
import com.badminton.shop.order.entity.OrderItem;
import com.badminton.shop.order.entity.OrderStatus;
import com.badminton.shop.order.entity.ShippingAddressSnapshot;
import com.badminton.shop.order.mapper.OrderMapper;
import com.badminton.shop.order.repository.OrderRepository;
import com.badminton.shop.payment.entity.Payment;
import com.badminton.shop.payment.entity.PaymentMethod;
import com.badminton.shop.payment.entity.PaymentStatus;
import com.badminton.shop.payment.repository.PaymentRepository;
import com.badminton.shop.payment.service.VNPayService;
import com.badminton.shop.user.entity.Address;
import com.badminton.shop.user.entity.User;
import com.badminton.shop.user.repository.AddressRepository;
import com.badminton.shop.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class OrderService {

    /** Miễn phí ship từ 2 triệu trở lên, ngược lại thu phí cố định — quy tắc đơn giản cho MVP. */
    private static final BigDecimal FREE_SHIP_THRESHOLD = BigDecimal.valueOf(2_000_000);
    private static final BigDecimal FLAT_SHIPPING_FEE = BigDecimal.valueOf(30_000);
    private static final DateTimeFormatter ORDER_CODE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final AddressRepository addressRepository;
    private final ProductVariantRepository variantRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final VNPayService vnPayService;
    private final OrderMapper orderMapper;

    @Transactional
    public OrderDetailResponse checkout(Long userId, CheckoutRequest request, String clientIp) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> AppException.businessRule("Giỏ hàng trống"));
        if (cart.getItems().isEmpty()) {
            throw AppException.businessRule("Giỏ hàng trống");
        }

        Address address = addressRepository.findByIdAndUserId(request.addressId(), userId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy địa chỉ giao hàng"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy người dùng"));

        // 1. Tạo order rỗng trước để lấy ID (IDENTITY -> insert ngay khi save),
        //    dùng ID đó sinh orderCode có ý nghĩa và đảm bảo duy nhất.
        Order order = Order.builder()
                .user(user)
                .orderCode(temporaryOrderCode())
                .status(OrderStatus.PENDING)
                .subtotalAmount(BigDecimal.ZERO)
                .shippingFee(BigDecimal.ZERO)
                .totalAmount(BigDecimal.ZERO)
                .shippingAddress(toSnapshot(address))
                .note(request.note())
                .build();
        order = orderRepository.save(order);
        order.setOrderCode(buildOrderCode(order.getId()));

        // 2. Khóa từng variant (SELECT ... FOR UPDATE), kiểm tra + trừ tồn kho, snapshot giá.
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem cartItem : cart.getItems()) {
            ProductVariant variant = variantRepository.findByIdForUpdate(cartItem.getVariant().getId())
                    .orElseThrow(() -> AppException.notFound("Không tìm thấy biến thể sản phẩm"));

            // Sản phẩm có thể bị admin ẩn SAU khi khách đã bỏ vào giỏ -> chặn ngay tại checkout.
            if (variant.getProduct().getStatus() == ProductStatus.HIDDEN) {
                throw AppException.businessRule(
                        "Sản phẩm \"" + variant.getProduct().getName() + "\" không còn được bán"
                                + " — vui lòng xóa khỏi giỏ hàng");
            }
            if (variant.getStockQuantity() < cartItem.getQuantity()) {
                throw AppException.businessRule(
                        "Sản phẩm \"" + variant.getProduct().getName() + " - " + variant.getVariantName()
                                + "\" chỉ còn " + variant.getStockQuantity() + " sản phẩm trong kho");
            }
            variant.setStockQuantity(variant.getStockQuantity() - cartItem.getQuantity());

            BigDecimal unitPrice = PriceCalculator.effectivePrice(variant);
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            subtotal = subtotal.add(lineTotal);

            order.getItems().add(OrderItem.builder()
                    .order(order)
                    .variant(variant)
                    .productName(variant.getProduct().getName())
                    .variantName(variant.getVariantName())
                    .sku(variant.getSku())
                    .unitPrice(unitPrice)
                    .quantity(cartItem.getQuantity())
                    .lineTotal(lineTotal)
                    .build());
        }

        BigDecimal shippingFee = subtotal.compareTo(FREE_SHIP_THRESHOLD) >= 0 ? BigDecimal.ZERO : FLAT_SHIPPING_FEE;
        order.setSubtotalAmount(subtotal);
        order.setShippingFee(shippingFee);
        order.setTotalAmount(subtotal.add(shippingFee));

        // 3. Tạo payment attempt đầu tiên. Lưu ngay để lấy payment.id làm 1 phần vnp_TxnRef.
        Payment payment = paymentRepository.save(Payment.builder()
                .order(order)
                .method(request.paymentMethod())
                .status(PaymentStatus.PENDING)
                .amount(order.getTotalAmount())
                .build());
        order.getPayments().add(payment);

        String paymentUrl = null;
        if (request.paymentMethod() == PaymentMethod.VNPAY) {
            String txnRef = order.getOrderCode() + "-" + payment.getId();
            payment.setTransactionId(txnRef);
            paymentUrl = vnPayService.buildPaymentUrl(
                    txnRef, order.getTotalAmount(), "Thanh toan don hang " + order.getOrderCode(), clientIp);
        }

        // 4. Đơn đã tạo thành công -> xóa giỏ hàng.
        cart.getItems().clear();

        return orderMapper.toDetail(order, paymentUrl);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> listOrders(Long userId, OrderStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Order> result = status != null
                ? orderRepository.findByUserIdAndStatus(userId, status, pageable)
                : orderRepository.findByUserId(userId, pageable);
        return PageResponse.from(result.map(OrderSummaryResponse::from));
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getByCode(Long userId, String orderCode) {
        Order order = findOwnedOrderOrThrow(userId, orderCode);
        return orderMapper.toDetail(order, null);
    }

    @Transactional
    public OrderDetailResponse cancel(Long userId, String orderCode) {
        Order order = findOwnedOrderOrThrow(userId, orderCode);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw AppException.businessRule("Chỉ có thể hủy đơn khi đang ở trạng thái PENDING");
        }

        for (OrderItem item : order.getItems()) {
            ProductVariant variant = variantRepository.findByIdForUpdate(item.getVariant().getId())
                    .orElseThrow(() -> AppException.notFound("Không tìm thấy biến thể sản phẩm"));
            variant.setStockQuantity(variant.getStockQuantity() + item.getQuantity());
        }
        order.setStatus(OrderStatus.CANCELLED);

        return orderMapper.toDetail(order, null);
    }

    private Order findOwnedOrderOrThrow(Long userId, String orderCode) {
        return orderRepository.findByOrderCodeAndUserId(orderCode, userId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy đơn hàng: " + orderCode));
    }

    private ShippingAddressSnapshot toSnapshot(Address address) {
        return new ShippingAddressSnapshot(
                address.getRecipientName(), address.getPhone(), address.getProvince(),
                address.getDistrict(), address.getWard(), address.getStreet());
    }

    private String temporaryOrderCode() {
        return "TMP" + System.nanoTime();
    }

    private String buildOrderCode(Long orderId) {
        String datePart = LocalDate.now().format(ORDER_CODE_DATE);
        return "BMT-" + datePart + "-" + String.format("%05d", orderId);
    }
}
