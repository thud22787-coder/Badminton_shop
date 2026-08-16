package com.badminton.shop.admin.service;

import com.badminton.shop.admin.config.InventoryProperties;
import com.badminton.shop.admin.dto.AdjustStockRequest;
import com.badminton.shop.admin.dto.InventoryItemResponse;
import com.badminton.shop.catalog.entity.ProductVariant;
import com.badminton.shop.catalog.repository.ProductVariantRepository;
import com.badminton.shop.common.dto.PageResponse;
import com.badminton.shop.common.exception.AppException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Quản lý tồn kho phía admin (STAFF + ADMIN, xem ADR-015).
 *
 * MỌI thao tác ghi tồn kho đều phải khóa row (findByIdForUpdate) — kể cả điều chỉnh thủ công,
 * vì có thể trùng lúc khách đang checkout cùng variant đó.
 */
@Service
@RequiredArgsConstructor
public class AdminInventoryService {

    private static final Logger log = LoggerFactory.getLogger(AdminInventoryService.class);

    private final ProductVariantRepository variantRepository;
    private final InventoryProperties inventoryProperties;

    @Transactional(readOnly = true)
    public PageResponse<InventoryItemResponse> list(String keyword, boolean lowStockOnly, int page, int size) {
        String pattern = (keyword == null || keyword.isBlank())
                ? null
                : "%" + keyword.trim().toLowerCase() + "%";
        Integer maxStock = lowStockOnly ? inventoryProperties.getLowStockThreshold() : null;

        // Pageable KHÔNG sort: thứ tự đã cố định bằng ORDER BY trong query.
        Page<ProductVariant> result = variantRepository.searchInventory(pattern, maxStock, PageRequest.of(page, size));
        return PageResponse.from(result.map(
                variant -> InventoryItemResponse.from(variant, inventoryProperties.getLowStockThreshold())));
    }

    /**
     * Cộng/trừ tồn kho theo delta. Không cho kết quả âm — DB có CHECK stock_quantity >= 0,
     * chặn ở đây để trả lỗi nghiệp vụ rõ ràng thay vì để bung DataIntegrityViolationException.
     */
    @Transactional
    public InventoryItemResponse adjust(Long variantId, AdjustStockRequest request) {
        if (request.delta() == 0) {
            throw AppException.businessRule("delta phải khác 0");
        }

        ProductVariant variant = variantRepository.findByIdForUpdate(variantId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy biến thể sản phẩm"));

        int newStock = variant.getStockQuantity() + request.delta();
        if (newStock < 0) {
            throw AppException.businessRule("Tồn kho không thể âm (hiện còn "
                    + variant.getStockQuantity() + ", yêu cầu điều chỉnh " + request.delta() + ")");
        }
        variant.setStockQuantity(newStock);

        // Chưa có bảng lịch sử stock_movements (ngoài phạm vi Phase 3) nên lý do chỉ vào log.
        log.info("Điều chỉnh tồn kho: sku={}, {} -> {} (delta={}), lý do: {}",
                variant.getSku(), variant.getStockQuantity() - request.delta(), newStock,
                request.delta(), request.reason() == null ? "(không ghi)" : request.reason());

        return InventoryItemResponse.from(variant, inventoryProperties.getLowStockThreshold());
    }
}
