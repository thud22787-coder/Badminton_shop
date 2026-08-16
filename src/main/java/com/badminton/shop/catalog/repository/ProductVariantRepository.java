package com.badminton.shop.catalog.repository;

import com.badminton.shop.catalog.entity.ProductVariant;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    /**
     * Khóa row bằng SELECT ... FOR UPDATE khi checkout/hủy đơn cần đọc-rồi-sửa
     * tồn kho, tránh 2 request cùng lúc trừ kho quá số lượng thực tế (race condition).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM ProductVariant v WHERE v.id = :id")
    Optional<ProductVariant> findByIdForUpdate(@Param("id") Long id);

    Optional<ProductVariant> findBySku(String sku);

    boolean existsBySku(String sku);

    /**
     * Danh sách tồn kho cho admin. JOIN FETCH product để DTO đọc tên sản phẩm không sinh N+1;
     * ORDER BY nằm trong query nên Pageable truyền vào phải là loại KHÔNG có sort.
     */
    @Query(value = """
            SELECT v FROM ProductVariant v JOIN FETCH v.product p
            WHERE (:keyword IS NULL OR LOWER(v.sku) LIKE :keyword OR LOWER(p.name) LIKE :keyword)
              AND (:maxStock IS NULL OR v.stockQuantity <= :maxStock)
            ORDER BY p.name ASC, v.sku ASC
            """,
            countQuery = """
                    SELECT COUNT(v) FROM ProductVariant v JOIN v.product p
                    WHERE (:keyword IS NULL OR LOWER(v.sku) LIKE :keyword OR LOWER(p.name) LIKE :keyword)
                      AND (:maxStock IS NULL OR v.stockQuantity <= :maxStock)
                    """)
    Page<ProductVariant> searchInventory(@Param("keyword") String keyword,
                                          @Param("maxStock") Integer maxStock,
                                          Pageable pageable);
}
