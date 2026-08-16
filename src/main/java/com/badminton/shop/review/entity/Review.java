package com.badminton.shop.review.entity;

import com.badminton.shop.catalog.entity.Product;
import com.badminton.shop.user.entity.User;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/**
 * Khớp bảng `reviews` (V5__reviews.sql). Unique (product_id, user_id) — mỗi user chỉ
 * đánh giá 1 sản phẩm 1 lần; sửa đánh giá cũ thay vì tạo thêm.
 */
@Entity
@Table(name = "reviews")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * V5 khai báo cột là TINYINT (1..5, có CHECK ở DB). Giữ kiểu int trong Java cho tiện dùng,
     * nhưng phải khai báo JDBC type là TINYINT — nếu không ddl-auto=validate sẽ báo lệch kiểu.
     */
    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private int rating;

    @Column(columnDefinition = "TEXT")
    private String comment;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
