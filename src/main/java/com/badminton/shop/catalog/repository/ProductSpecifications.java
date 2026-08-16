package com.badminton.shop.catalog.repository;

import com.badminton.shop.catalog.entity.Product;
import com.badminton.shop.catalog.entity.ProductAttribute;
import com.badminton.shop.catalog.entity.ProductStatus;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.Collection;

/**
 * Bộ điều kiện lọc động cho /api/v1/products, khớp query params trong docs/API.md
 * (q, brand, category, attr, priceMin, priceMax). Mỗi method trả về 1 Specification
 * độc lập; ProductService ghép chúng lại bằng Specification.allOf(...).
 */
public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<Product> hasStatus(ProductStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Product> nameOrDescriptionContains(String keyword) {
        String pattern = "%" + keyword.toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("name")), pattern),
                cb.like(cb.lower(root.get("description")), pattern));
    }

    public static Specification<Product> hasBrandSlug(String brandSlug) {
        return (root, query, cb) -> cb.equal(root.join("brand").get("slug"), brandSlug);
    }

    /**
     * Lọc theo danh mục, TÍNH CẢ danh mục con cháu.
     * <p>
     * Sản phẩm luôn được gán vào danh mục lá (vd: "Giày nam"), nên nếu chỉ so khớp đúng slug
     * thì chọn danh mục gốc ("Giày cầu lông") sẽ ra 0 kết quả — không phải điều khách hàng
     * mong đợi khi bấm vào một ngành hàng. Danh sách id đã được CategoryService khai triển sẵn.
     */
    public static Specification<Product> hasCategoryIdIn(Collection<Long> categoryIds) {
        return (root, query, cb) -> root.join("category").get("id").in(categoryIds);
    }

    public static Specification<Product> priceGreaterThanOrEqual(BigDecimal min) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(effectivePriceExpression(root, cb), min);
    }

    public static Specification<Product> priceLessThanOrEqual(BigDecimal max) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(effectivePriceExpression(root, cb), max);
    }

    /** Yêu cầu tồn tại một product_attribute khớp đúng cặp key/value (dùng EXISTS subquery để AND nhiều cặp). */
    public static Specification<Product> hasAttribute(String key, String value) {
        return (root, query, cb) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            var attrRoot = subquery.from(ProductAttribute.class);
            subquery.select(attrRoot.get("id"));
            Predicate sameProduct = cb.equal(attrRoot.get("product"), root);
            Predicate keyMatch = cb.equal(cb.lower(attrRoot.get("attrKey")), key.toLowerCase());
            Predicate valueMatch = cb.equal(cb.lower(attrRoot.get("attrValue")), value.toLowerCase());
            subquery.where(cb.and(sameProduct, keyMatch, valueMatch));
            return cb.exists(subquery);
        };
    }

    /** giá hiệu lực = sale_price nếu có, ngược lại base_price — dùng chung cho lọc khoảng giá. */
    private static jakarta.persistence.criteria.Expression<BigDecimal> effectivePriceExpression(
            jakarta.persistence.criteria.Root<Product> root,
            jakarta.persistence.criteria.CriteriaBuilder cb) {
        return cb.coalesce(root.get("salePrice"), root.get("basePrice"));
    }
}
