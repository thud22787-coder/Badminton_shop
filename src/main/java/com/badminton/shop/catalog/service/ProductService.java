package com.badminton.shop.catalog.service;

import com.badminton.shop.common.dto.PageResponse;
import com.badminton.shop.catalog.dto.ProductDetailResponse;
import com.badminton.shop.catalog.dto.ProductSummaryResponse;
import com.badminton.shop.catalog.entity.Product;
import com.badminton.shop.catalog.entity.ProductStatus;
import com.badminton.shop.catalog.mapper.ProductMapper;
import com.badminton.shop.catalog.repository.ProductRepository;
import com.badminton.shop.catalog.repository.ProductSpecifications;
import com.badminton.shop.common.exception.AppException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Đọc catalog cho khách hàng (public). Ghi/sửa sản phẩm thuộc module admin (Phase 3).
 */
@Service
@RequiredArgsConstructor
public class ProductService {

    /** Whitelist field cho phép sort, tránh inject property JPA tùy ý qua query param. */
    private static final Set<String> SORTABLE_FIELDS = Set.of("basePrice", "salePrice", "ratingAvg", "createdAt");

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final CategoryService categoryService;

    /**
     * readOnly=true giữ Hibernate session mở xuyên suốt method, để productMapper
     * (chạy trong cùng transaction) load được các quan hệ LAZY (brand, category,
     * attributes, variants, images) mà không ném LazyInitializationException.
     */
    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> search(String q, String brandSlug, String categorySlug,
                                                         String attr, BigDecimal priceMin, BigDecimal priceMax,
                                                         String sort, int page, int size) {
        Specification<Product> spec = Specification.allOf(ProductSpecifications.hasStatus(ProductStatus.ACTIVE));

        if (q != null && !q.isBlank()) {
            spec = spec.and(ProductSpecifications.nameOrDescriptionContains(q.trim()));
        }
        if (brandSlug != null && !brandSlug.isBlank()) {
            spec = spec.and(ProductSpecifications.hasBrandSlug(brandSlug));
        }
        if (categorySlug != null && !categorySlug.isBlank()) {
            // Gồm cả danh mục con: chọn ngành hàng gốc ("Giày cầu lông") phải ra sản phẩm nằm
            // ở danh mục lá ("Giày nam"/"Giày nữ"), vì sản phẩm không bao giờ gán vào node gốc.
            List<Long> categoryIds = categoryService.collectCategoryIdsIncludingDescendants(categorySlug.trim());
            spec = spec.and(ProductSpecifications.hasCategoryIdIn(categoryIds));
        }
        if (priceMin != null) {
            spec = spec.and(ProductSpecifications.priceGreaterThanOrEqual(priceMin));
        }
        if (priceMax != null) {
            spec = spec.and(ProductSpecifications.priceLessThanOrEqual(priceMax));
        }
        for (String[] pair : parseAttrFilter(attr)) {
            spec = spec.and(ProductSpecifications.hasAttribute(pair[0], pair[1]));
        }

        Pageable pageable = PageRequest.of(page, size, parseSort(sort));
        Page<Product> result = productRepository.findAll(spec, pageable);
        return PageResponse.from(result.map(productMapper::toSummary));
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy sản phẩm: " + slug));
        // HIDDEN = admin đã ẩn/xóa mềm sản phẩm -> không cho xem qua URL trực tiếp dù biết slug.
        // OUT_OF_STOCK vẫn hiển thị bình thường (hết hàng không có nghĩa là ẩn).
        if (product.getStatus() == ProductStatus.HIDDEN) {
            throw AppException.notFound("Không tìm thấy sản phẩm: " + slug);
        }
        return productMapper.toDetail(product);
    }

    /** "weight:4U,balance:head-heavy" -> [["weight","4U"], ["balance","head-heavy"]] */
    private List<String[]> parseAttrFilter(String attr) {
        List<String[]> pairs = new ArrayList<>();
        if (attr == null || attr.isBlank()) {
            return pairs;
        }
        for (String token : attr.split(",")) {
            String[] kv = token.split(":", 2);
            if (kv.length == 2 && !kv[0].isBlank() && !kv[1].isBlank()) {
                pairs.add(new String[]{kv[0].trim(), kv[1].trim()});
            }
        }
        return pairs;
    }

    /** "salePrice,asc" -> Sort.by(ASC, "salePrice"). Mặc định createdAt,desc nếu không hợp lệ. */
    private Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        String[] parts = sort.split(",", 2);
        String field = parts[0].trim();
        if (!SORTABLE_FIELDS.contains(field)) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        Sort.Direction direction = (parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim()))
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(direction, field);
    }
}
