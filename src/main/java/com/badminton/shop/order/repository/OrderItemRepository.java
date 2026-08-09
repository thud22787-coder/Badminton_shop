package com.badminton.shop.order.repository;

import com.badminton.shop.order.entity.OrderItem;
import com.badminton.shop.order.entity.OrderStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    /** Variant đã nằm trong đơn hàng nào chưa — dùng để chặn xóa cứng (FK ON DELETE RESTRICT). */
    boolean existsByVariantId(Long variantId);

    /**
     * Top sản phẩm bán chạy. Doanh thu/số lượng lấy từ order_items (SNAPSHOT giá lúc mua),
     * KHÔNG join sang products lấy giá hiện tại. Gom theo variant.product để cộng mọi biến thể.
     * Mỗi dòng: [productId, productName, tổng số lượng, tổng doanh thu].
     */
    @Query("""
            SELECT p.id, p.name, SUM(oi.quantity), SUM(oi.lineTotal)
            FROM OrderItem oi
            JOIN oi.order o
            JOIN oi.variant v
            JOIN v.product p
            WHERE o.status IN :statuses AND o.createdAt >= :from AND o.createdAt < :to
            GROUP BY p.id, p.name
            ORDER BY SUM(oi.quantity) DESC
            """)
    List<Object[]> findTopSellingProducts(@Param("statuses") List<OrderStatus> statuses,
                                           @Param("from") Instant from,
                                           @Param("to") Instant to,
                                           Pageable pageable);
}
