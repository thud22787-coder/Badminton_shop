package com.badminton.shop.order.repository;

import com.badminton.shop.order.entity.Order;
import com.badminton.shop.order.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    Optional<Order> findByOrderCode(String orderCode);

    Optional<Order> findByOrderCodeAndUserId(String orderCode, Long userId);

    Page<Order> findByUserId(Long userId, Pageable pageable);

    Page<Order> findByUserIdAndStatus(Long userId, OrderStatus status, Pageable pageable);

    long countByUserId(Long userId);

    /**
     * Doanh thu = tổng total_amount của đơn đã thực sự bán được.
     * Chỉ tính PAID/SHIPPING/DELIVERED/COMPLETED — loại PENDING (chưa trả tiền),
     * CANCELLED và REFUNDED (không còn là doanh thu).
     */
    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o
            WHERE o.status IN :statuses AND o.createdAt >= :from AND o.createdAt < :to
            """)
    BigDecimal sumRevenue(@Param("statuses") List<OrderStatus> statuses,
                          @Param("from") Instant from,
                          @Param("to") Instant to);

    @Query("""
            SELECT COUNT(o) FROM Order o
            WHERE o.status IN :statuses AND o.createdAt >= :from AND o.createdAt < :to
            """)
    long countByStatuses(@Param("statuses") List<OrderStatus> statuses,
                         @Param("from") Instant from,
                         @Param("to") Instant to);

    /** Đếm đơn theo từng trạng thái trong khoảng thời gian — mỗi dòng là [status, count]. */
    @Query("""
            SELECT o.status, COUNT(o) FROM Order o
            WHERE o.createdAt >= :from AND o.createdAt < :to
            GROUP BY o.status
            """)
    List<Object[]> countGroupedByStatus(@Param("from") Instant from, @Param("to") Instant to);
}
