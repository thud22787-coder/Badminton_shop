package com.badminton.shop.catalog.repository;

import com.badminton.shop.catalog.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Optional<Product> findBySlug(String slug);

    boolean existsBySlug(String slug);

    /** Dùng khi sửa sản phẩm: slug được phép trùng với chính nó, không được trùng sản phẩm khác. */
    boolean existsBySlugAndIdNot(String slug, Long id);

    long countByBrandId(Long brandId);

    long countByCategoryId(Long categoryId);
}
