package com.badminton.shop.catalog.repository;

import com.badminton.shop.catalog.entity.ProductVariant;
import jakarta.persistence.LockModeType;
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
}
