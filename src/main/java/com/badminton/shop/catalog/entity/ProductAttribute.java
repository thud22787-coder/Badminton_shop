package com.badminton.shop.catalog.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Khớp bảng `product_attributes` (V2__catalog.sql). Key-value linh hoạt:
 * weight, balance, flex, string_tension, play_style, level... — nền tảng cho RAG.
 */
@Entity
@Table(name = "product_attributes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductAttribute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "attr_key", nullable = false, length = 60)
    private String attrKey;

    @Column(name = "attr_value", nullable = false, length = 255)
    private String attrValue;
}
