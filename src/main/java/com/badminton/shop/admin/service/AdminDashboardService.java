package com.badminton.shop.admin.service;

import com.badminton.shop.admin.config.InventoryProperties;
import com.badminton.shop.admin.dto.DashboardSummaryResponse;
import com.badminton.shop.admin.dto.TopProductResponse;
import com.badminton.shop.catalog.repository.ProductVariantRepository;
import com.badminton.shop.order.entity.OrderStatus;
import com.badminton.shop.order.repository.OrderItemRepository;
import com.badminton.shop.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Dashboard cho admin — 👑 CHỈ ADMIN (ADR-015). Toàn bộ là read-only aggregate.
 *
 * Doanh thu và số lượng bán lấy từ order_items/orders với giá SNAPSHOT lúc mua, tuyệt đối
 * không join sang products để lấy giá hiện tại (xem PROJECT_CONTEXT.md § Important Constraints).
 * Mọi phép cộng làm bằng aggregate query trong DB, không load hết đơn về rồi cộng trong Java.
 */
@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    /** Đơn được tính là đã bán được: đã trả tiền và chưa bị hoàn/hủy. */
    private static final List<OrderStatus> REVENUE_STATUSES = List.of(
            OrderStatus.PAID, OrderStatus.SHIPPING, OrderStatus.DELIVERED, OrderStatus.COMPLETED);

    private static final int DEFAULT_RANGE_DAYS = 30;

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductVariantRepository variantRepository;
    private final InventoryProperties inventoryProperties;

    @Transactional(readOnly = true)
    public DashboardSummaryResponse summary(Instant from, Instant to) {
        Instant end = to != null ? to : Instant.now();
        Instant start = from != null ? from : end.minus(DEFAULT_RANGE_DAYS, ChronoUnit.DAYS);

        BigDecimal revenue = orderRepository.sumRevenue(REVENUE_STATUSES, start, end);
        long paidOrderCount = orderRepository.countByStatuses(REVENUE_STATUSES, start, end);

        Map<OrderStatus, Long> countByStatus = new EnumMap<>(OrderStatus.class);
        for (OrderStatus status : OrderStatus.values()) {
            countByStatus.put(status, 0L);   // luôn trả đủ 7 trạng thái, kể cả khi count = 0
        }
        for (Object[] row : orderRepository.countGroupedByStatus(start, end)) {
            countByStatus.put((OrderStatus) row[0], (Long) row[1]);
        }

        long lowStockCount = variantRepository
                .searchInventory(null, inventoryProperties.getLowStockThreshold(), PageRequest.of(0, 1))
                .getTotalElements();

        return new DashboardSummaryResponse(start, end, revenue, paidOrderCount, countByStatus, lowStockCount);
    }

    @Transactional(readOnly = true)
    public List<TopProductResponse> topProducts(Instant from, Instant to, int limit) {
        Instant end = to != null ? to : Instant.now();
        Instant start = from != null ? from : end.minus(DEFAULT_RANGE_DAYS, ChronoUnit.DAYS);

        return orderItemRepository
                .findTopSellingProducts(REVENUE_STATUSES, start, end, PageRequest.of(0, limit))
                .stream()
                .map(row -> new TopProductResponse(
                        (Long) row[0],
                        (String) row[1],
                        ((Number) row[2]).longValue(),
                        (BigDecimal) row[3]))
                .toList();
    }
}
