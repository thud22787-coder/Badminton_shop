package com.badminton.shop.order.repository;

import com.badminton.shop.order.entity.Order;
import com.badminton.shop.order.entity.OrderStatus;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;

/**
 * Bộ lọc động cho GET /api/v1/admin/orders (status, khoảng ngày, orderCode, email khách).
 * Cùng kiểu với ProductSpecifications — AdminOrderService ghép lại bằng Specification.allOf().
 */
public final class OrderSpecifications {

    private OrderSpecifications() {
    }

    public static Specification<Order> hasStatus(OrderStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Order> orderCodeContains(String keyword) {
        String pattern = "%" + keyword.toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("orderCode")), pattern);
    }

    public static Specification<Order> customerEmailContains(String keyword) {
        String pattern = "%" + keyword.toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.join("user").get("email")), pattern);
    }

    public static Specification<Order> createdFrom(Instant from) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), from);
    }

    public static Specification<Order> createdBefore(Instant to) {
        return (root, query, cb) -> cb.lessThan(root.get("createdAt"), to);
    }
}
