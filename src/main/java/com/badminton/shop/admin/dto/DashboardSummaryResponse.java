package com.badminton.shop.admin.dto;

import com.badminton.shop.order.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/**
 * Khớp docs/API.md § 9.6 GET /admin/dashboard/summary.
 * revenue chỉ tính đơn PAID/SHIPPING/DELIVERED/COMPLETED (xem OrderRepository.sumRevenue).
 */
public record DashboardSummaryResponse(
        Instant from,
        Instant to,
        BigDecimal revenue,
        long paidOrderCount,
        Map<OrderStatus, Long> orderCountByStatus,
        long lowStockVariantCount
) {
}
