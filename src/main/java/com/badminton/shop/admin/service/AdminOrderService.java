package com.badminton.shop.admin.service;

import com.badminton.shop.admin.dto.AdminOrderDetailResponse;
import com.badminton.shop.admin.dto.AdminOrderSummaryResponse;
import com.badminton.shop.catalog.entity.ProductVariant;
import com.badminton.shop.catalog.repository.ProductVariantRepository;
import com.badminton.shop.common.dto.PageResponse;
import com.badminton.shop.common.exception.AppException;
import com.badminton.shop.order.entity.Order;
import com.badminton.shop.order.entity.OrderItem;
import com.badminton.shop.order.entity.OrderStatus;
import com.badminton.shop.order.repository.OrderRepository;
import com.badminton.shop.order.repository.OrderSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Quản lý đơn hàng phía admin (STAFF + ADMIN, xem ADR-015).
 *
 * Chuyển trạng thái phải đi đúng state machine đã định nghĩa ở OrderStatus — không tin
 * status client gửi lên. Chuyển sang CANCELLED/REFUNDED phải HOÀN KHO có khóa row, dùng
 * lại đúng cơ chế findByIdForUpdate như OrderService.checkout()/cancel().
 */
@Service
@RequiredArgsConstructor
public class AdminOrderService {

    /**
     * Khớp state machine ghi trong OrderStatus:
     * PENDING -> PAID -> SHIPPING -> DELIVERED -> COMPLETED; PENDING -> CANCELLED; PAID -> REFUNDED.
     * CANCELLED/COMPLETED/REFUNDED là trạng thái cuối, không chuyển đi đâu được nữa.
     */
    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            OrderStatus.PENDING, EnumSet.of(OrderStatus.PAID, OrderStatus.CANCELLED),
            OrderStatus.PAID, EnumSet.of(OrderStatus.SHIPPING, OrderStatus.REFUNDED),
            OrderStatus.SHIPPING, EnumSet.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED, EnumSet.of(OrderStatus.COMPLETED),
            OrderStatus.COMPLETED, EnumSet.noneOf(OrderStatus.class),
            OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class),
            OrderStatus.REFUNDED, EnumSet.noneOf(OrderStatus.class));

    /** Hai trạng thái này nghĩa là hàng không bán nữa -> trả tồn kho về. */
    private static final Set<OrderStatus> STOCK_RELEASING_STATUSES =
            EnumSet.of(OrderStatus.CANCELLED, OrderStatus.REFUNDED);

    private final OrderRepository orderRepository;
    private final ProductVariantRepository variantRepository;

    @Transactional(readOnly = true)
    public PageResponse<AdminOrderSummaryResponse> list(OrderStatus status, String orderCode, String email,
                                                          Instant from, Instant to, int page, int size) {
        Specification<Order> spec = Specification.allOf();

        if (status != null) {
            spec = spec.and(OrderSpecifications.hasStatus(status));
        }
        if (orderCode != null && !orderCode.isBlank()) {
            spec = spec.and(OrderSpecifications.orderCodeContains(orderCode.trim()));
        }
        if (email != null && !email.isBlank()) {
            spec = spec.and(OrderSpecifications.customerEmailContains(email.trim()));
        }
        if (from != null) {
            spec = spec.and(OrderSpecifications.createdFrom(from));
        }
        if (to != null) {
            spec = spec.and(OrderSpecifications.createdBefore(to));
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Order> result = orderRepository.findAll(spec, pageable);
        return PageResponse.from(result.map(AdminOrderSummaryResponse::from));
    }

    @Transactional(readOnly = true)
    public AdminOrderDetailResponse getByCode(String orderCode) {
        return AdminOrderDetailResponse.from(findOrderOrThrow(orderCode));
    }

    @Transactional
    public AdminOrderDetailResponse updateStatus(String orderCode, OrderStatus newStatus) {
        Order order = findOrderOrThrow(orderCode);
        OrderStatus current = order.getStatus();

        if (current == newStatus) {
            throw AppException.businessRule("Đơn hàng đã ở trạng thái " + newStatus);
        }
        if (!ALLOWED_TRANSITIONS.getOrDefault(current, Set.of()).contains(newStatus)) {
            throw AppException.businessRule(
                    "Không thể chuyển đơn từ " + current + " sang " + newStatus);
        }

        if (STOCK_RELEASING_STATUSES.contains(newStatus)) {
            restoreStock(order);
        }
        order.setStatus(newStatus);

        return AdminOrderDetailResponse.from(order);
    }

    /** Hoàn kho có khóa row — bắt buộc, vì khách khác có thể đang checkout cùng variant. */
    private void restoreStock(Order order) {
        for (OrderItem item : order.getItems()) {
            ProductVariant variant = variantRepository.findByIdForUpdate(item.getVariant().getId())
                    .orElseThrow(() -> AppException.notFound("Không tìm thấy biến thể sản phẩm"));
            variant.setStockQuantity(variant.getStockQuantity() + item.getQuantity());
        }
    }

    private Order findOrderOrThrow(String orderCode) {
        return orderRepository.findByOrderCode(orderCode)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy đơn hàng: " + orderCode));
    }
}
