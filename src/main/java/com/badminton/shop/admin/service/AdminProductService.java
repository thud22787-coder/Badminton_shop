package com.badminton.shop.admin.service;

import com.badminton.shop.admin.dto.AdminAttributesRequest;
import com.badminton.shop.admin.dto.AdminProductImageRequest;
import com.badminton.shop.admin.dto.AdminProductRequest;
import com.badminton.shop.admin.dto.AdminProductSummaryResponse;
import com.badminton.shop.admin.dto.AdminVariantRequest;
import com.badminton.shop.catalog.dto.ProductDetailResponse;
import com.badminton.shop.catalog.entity.Brand;
import com.badminton.shop.catalog.entity.Category;
import com.badminton.shop.catalog.entity.Product;
import com.badminton.shop.catalog.entity.ProductAttribute;
import com.badminton.shop.catalog.entity.ProductImage;
import com.badminton.shop.catalog.entity.ProductStatus;
import com.badminton.shop.catalog.entity.ProductVariant;
import com.badminton.shop.catalog.mapper.ProductMapper;
import com.badminton.shop.catalog.repository.BrandRepository;
import com.badminton.shop.catalog.repository.CategoryRepository;
import com.badminton.shop.catalog.repository.ProductRepository;
import com.badminton.shop.catalog.repository.ProductSpecifications;
import com.badminton.shop.catalog.repository.ProductVariantRepository;
import com.badminton.shop.common.dto.PageResponse;
import com.badminton.shop.common.exception.AppException;
import com.badminton.shop.common.exception.ErrorCode;
import com.badminton.shop.order.repository.OrderItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * CRUD sản phẩm phía admin — 👑 CHỈ ADMIN (ADR-015).
 *
 * Quy tắc bắt buộc:
 * - Xóa sản phẩm là XÓA MỀM (status = HIDDEN). order_items tham chiếu product_variants với
 *   ON DELETE RESTRICT nên xóa cứng sẽ làm vỡ đơn hàng cũ (snapshot vẫn cần variant tồn tại).
 * - Xóa biến thể chỉ được phép khi biến thể chưa nằm trong đơn hàng nào.
 * - product_attributes giữ nguyên dạng key-value (nền tảng RAG Phase 4).
 */
@Service
@RequiredArgsConstructor
public class AdminProductService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final BrandRepository brandRepository;
    private final CategoryRepository categoryRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductMapper productMapper;

    // ----- Product -----

    /** Khác bản public ở chỗ KHÔNG lọc status — admin phải thấy cả sản phẩm đã ẩn. */
    @Transactional(readOnly = true)
    public PageResponse<AdminProductSummaryResponse> list(String q, ProductStatus status, int page, int size) {
        Specification<Product> spec = Specification.allOf();
        if (q != null && !q.isBlank()) {
            spec = spec.and(ProductSpecifications.nameOrDescriptionContains(q.trim()));
        }
        if (status != null) {
            spec = spec.and(ProductSpecifications.hasStatus(status));
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"));
        Page<Product> result = productRepository.findAll(spec, pageable);
        return PageResponse.from(result.map(AdminProductSummaryResponse::from));
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getById(Long id) {
        return productMapper.toDetail(findProductOrThrow(id));
    }

    @Transactional
    public ProductDetailResponse create(AdminProductRequest request) {
        if (productRepository.existsBySlug(request.slug())) {
            throw AppException.conflict("Slug đã tồn tại: " + request.slug());
        }

        Product product = Product.builder()
                .name(request.name())
                .slug(request.slug())
                .description(request.description())
                .brand(findBrandOrThrow(request.brandId()))
                .category(findCategoryOrThrow(request.categoryId()))
                .basePrice(request.basePrice())
                .salePrice(request.salePrice())
                .status(request.status())
                .build();

        return productMapper.toDetail(productRepository.save(product));
    }

    @Transactional
    public ProductDetailResponse update(Long id, AdminProductRequest request) {
        Product product = findProductOrThrow(id);

        if (productRepository.existsBySlugAndIdNot(request.slug(), id)) {
            throw AppException.conflict("Slug đã tồn tại: " + request.slug());
        }

        product.setName(request.name());
        product.setSlug(request.slug());
        product.setDescription(request.description());
        product.setBrand(findBrandOrThrow(request.brandId()));
        product.setCategory(findCategoryOrThrow(request.categoryId()));
        product.setBasePrice(request.basePrice());
        product.setSalePrice(request.salePrice());
        product.setStatus(request.status());

        return productMapper.toDetail(product);
    }

    /** Xóa mềm: chuyển sang HIDDEN. Sản phẩm biến mất khỏi API public nhưng đơn cũ vẫn nguyên vẹn. */
    @Transactional
    public void softDelete(Long id) {
        Product product = findProductOrThrow(id);
        if (product.getStatus() == ProductStatus.HIDDEN) {
            throw AppException.conflict("Sản phẩm đã được ẩn trước đó");
        }
        product.setStatus(ProductStatus.HIDDEN);
    }

    // ----- Variant -----

    @Transactional
    public ProductDetailResponse addVariant(Long productId, AdminVariantRequest request) {
        Product product = findProductOrThrow(productId);
        if (variantRepository.existsBySku(request.sku())) {
            throw AppException.conflict("SKU đã tồn tại: " + request.sku());
        }

        product.getVariants().add(ProductVariant.builder()
                .product(product)
                .sku(request.sku())
                .variantName(request.variantName())
                .priceOverride(request.priceOverride())
                .stockQuantity(request.stockQuantity())
                .build());

        // Flush để variant mới có ID thật trước khi build DTO — cascade chỉ ghi lúc commit,
        // map sớm sẽ trả id=null (đúng lỗi đã gặp với CartItem ở Phase 2).
        productRepository.flush();
        return productMapper.toDetail(product);
    }

    @Transactional
    public ProductDetailResponse updateVariant(Long productId, Long variantId, AdminVariantRequest request) {
        Product product = findProductOrThrow(productId);
        ProductVariant variant = findVariantOfProductOrThrow(product, variantId);

        if (!variant.getSku().equals(request.sku()) && variantRepository.existsBySku(request.sku())) {
            throw AppException.conflict("SKU đã tồn tại: " + request.sku());
        }

        variant.setSku(request.sku());
        variant.setVariantName(request.variantName());
        variant.setPriceOverride(request.priceOverride());
        variant.setStockQuantity(request.stockQuantity());

        return productMapper.toDetail(product);
    }

    @Transactional
    public ProductDetailResponse deleteVariant(Long productId, Long variantId) {
        Product product = findProductOrThrow(productId);
        ProductVariant variant = findVariantOfProductOrThrow(product, variantId);

        if (orderItemRepository.existsByVariantId(variantId)) {
            throw AppException.conflict(
                    "Không thể xóa biến thể đã có trong đơn hàng — hãy đặt tồn kho về 0 hoặc ẩn sản phẩm");
        }
        product.getVariants().remove(variant);   // orphanRemoval = true -> Hibernate xóa row

        return productMapper.toDetail(product);
    }

    // ----- Attributes -----

    /** Ghi đè toàn bộ bộ key-value (PUT, không phải PATCH). */
    @Transactional
    public ProductDetailResponse replaceAttributes(Long productId, AdminAttributesRequest request) {
        Product product = findProductOrThrow(productId);

        product.getAttributes().clear();
        for (Map.Entry<String, String> entry : request.attributes().entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()
                    || entry.getValue() == null || entry.getValue().isBlank()) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Thuộc tính phải có cả key lẫn value");
            }
            product.getAttributes().add(ProductAttribute.builder()
                    .product(product)
                    .attrKey(entry.getKey().trim())
                    .attrValue(entry.getValue().trim())
                    .build());
        }

        return productMapper.toDetail(product);
    }

    // ----- Images -----

    @Transactional
    public ProductDetailResponse addImage(Long productId, AdminProductImageRequest request) {
        Product product = findProductOrThrow(productId);

        if (request.isPrimary()) {
            clearPrimaryFlags(product);
        }
        product.getImages().add(ProductImage.builder()
                .product(product)
                .url(request.url())
                .sortOrder(request.sortOrder())
                .primary(request.isPrimary())
                .build());

        productRepository.flush();   // ảnh mới cần có ID thật trong response (xem addVariant)
        return productMapper.toDetail(product);
    }

    @Transactional
    public ProductDetailResponse deleteImage(Long productId, Long imageId) {
        Product product = findProductOrThrow(productId);
        ProductImage image = findImageOfProductOrThrow(product, imageId);

        product.getImages().remove(image);
        return productMapper.toDetail(product);
    }

    /** Chỉ 1 ảnh được là đại diện — DB không có ràng buộc này nên phải tự bảo đảm ở service. */
    @Transactional
    public ProductDetailResponse setPrimaryImage(Long productId, Long imageId) {
        Product product = findProductOrThrow(productId);
        ProductImage image = findImageOfProductOrThrow(product, imageId);

        clearPrimaryFlags(product);
        image.setPrimary(true);

        return productMapper.toDetail(product);
    }

    private void clearPrimaryFlags(Product product) {
        product.getImages().forEach(image -> image.setPrimary(false));
    }

    // ----- Helpers -----

    private Product findProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy sản phẩm id=" + id));
    }

    private ProductVariant findVariantOfProductOrThrow(Product product, Long variantId) {
        return product.getVariants().stream()
                .filter(variant -> variant.getId().equals(variantId))
                .findFirst()
                .orElseThrow(() -> AppException.notFound("Không tìm thấy biến thể của sản phẩm này"));
    }

    private ProductImage findImageOfProductOrThrow(Product product, Long imageId) {
        return product.getImages().stream()
                .filter(image -> image.getId().equals(imageId))
                .findFirst()
                .orElseThrow(() -> AppException.notFound("Không tìm thấy ảnh của sản phẩm này"));
    }

    private Brand findBrandOrThrow(Long brandId) {
        return brandRepository.findById(brandId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy thương hiệu id=" + brandId));
    }

    private Category findCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy danh mục id=" + categoryId));
    }
}
