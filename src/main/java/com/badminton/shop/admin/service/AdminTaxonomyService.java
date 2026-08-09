package com.badminton.shop.admin.service;

import com.badminton.shop.admin.dto.AdminBrandRequest;
import com.badminton.shop.admin.dto.AdminCategoryRequest;
import com.badminton.shop.catalog.dto.BrandResponse;
import com.badminton.shop.catalog.dto.CategoryRef;
import com.badminton.shop.catalog.entity.Brand;
import com.badminton.shop.catalog.entity.Category;
import com.badminton.shop.catalog.repository.BrandRepository;
import com.badminton.shop.catalog.repository.CategoryRepository;
import com.badminton.shop.catalog.repository.ProductRepository;
import com.badminton.shop.common.exception.AppException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CRUD thương hiệu + danh mục phía admin — 👑 CHỈ ADMIN (ADR-015).
 *
 * Cả 2 bảng đều được products tham chiếu với ON DELETE RESTRICT, nên phải tự kiểm tra
 * và trả CONFLICT có thông báo dễ hiểu thay vì để DataIntegrityViolationException bung ra.
 */
@Service
@RequiredArgsConstructor
public class AdminTaxonomyService {

    private final BrandRepository brandRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    // ----- Brand -----

    @Transactional
    public BrandResponse createBrand(AdminBrandRequest request) {
        if (brandRepository.existsBySlug(request.slug())) {
            throw AppException.conflict("Slug thương hiệu đã tồn tại: " + request.slug());
        }
        Brand brand = Brand.builder()
                .name(request.name())
                .slug(request.slug())
                .logoUrl(request.logoUrl())
                .description(request.description())
                .build();
        return BrandResponse.from(brandRepository.save(brand));
    }

    @Transactional
    public BrandResponse updateBrand(Long id, AdminBrandRequest request) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy thương hiệu id=" + id));
        if (brandRepository.existsBySlugAndIdNot(request.slug(), id)) {
            throw AppException.conflict("Slug thương hiệu đã tồn tại: " + request.slug());
        }

        brand.setName(request.name());
        brand.setSlug(request.slug());
        brand.setLogoUrl(request.logoUrl());
        brand.setDescription(request.description());
        return BrandResponse.from(brand);
    }

    @Transactional
    public void deleteBrand(Long id) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy thương hiệu id=" + id));

        long productCount = productRepository.countByBrandId(id);
        if (productCount > 0) {
            throw AppException.conflict(
                    "Không thể xóa thương hiệu đang có " + productCount + " sản phẩm");
        }
        brandRepository.delete(brand);
    }

    // ----- Category -----

    @Transactional
    public CategoryRef createCategory(AdminCategoryRequest request) {
        if (categoryRepository.existsBySlug(request.slug())) {
            throw AppException.conflict("Slug danh mục đã tồn tại: " + request.slug());
        }
        Category category = Category.builder()
                .name(request.name())
                .slug(request.slug())
                .parent(resolveParent(request.parentId(), null))
                .sortOrder(request.sortOrder())
                .build();
        return CategoryRef.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryRef updateCategory(Long id, AdminCategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy danh mục id=" + id));
        if (categoryRepository.existsBySlugAndIdNot(request.slug(), id)) {
            throw AppException.conflict("Slug danh mục đã tồn tại: " + request.slug());
        }

        category.setName(request.name());
        category.setSlug(request.slug());
        category.setParent(resolveParent(request.parentId(), id));
        category.setSortOrder(request.sortOrder());
        return CategoryRef.from(category);
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy danh mục id=" + id));

        long productCount = productRepository.countByCategoryId(id);
        if (productCount > 0) {
            throw AppException.conflict("Không thể xóa danh mục đang có " + productCount + " sản phẩm");
        }
        long childCount = categoryRepository.countByParentId(id);
        if (childCount > 0) {
            throw AppException.conflict("Không thể xóa danh mục đang có " + childCount + " danh mục con");
        }
        categoryRepository.delete(category);
    }

    /**
     * Tìm danh mục cha và chặn tạo vòng lặp trong cây (A là con của B, rồi đặt B là con của A —
     * sẽ làm CategoryService.listTree() không bao giờ dừng khi duyệt).
     *
     * @param selfId id của danh mục đang sửa, null khi tạo mới
     */
    private Category resolveParent(Long parentId, Long selfId) {
        if (parentId == null) {
            return null;
        }
        if (parentId.equals(selfId)) {
            throw AppException.businessRule("Danh mục không thể là cha của chính nó");
        }

        Category parent = categoryRepository.findById(parentId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy danh mục cha id=" + parentId));

        if (selfId != null) {
            for (Category ancestor = parent; ancestor != null; ancestor = ancestor.getParent()) {
                if (selfId.equals(ancestor.getId())) {
                    throw AppException.businessRule(
                            "Không thể đặt danh mục con làm danh mục cha (tạo vòng lặp trong cây)");
                }
            }
        }
        return parent;
    }
}
