package com.badminton.shop.catalog.service;

import com.badminton.shop.catalog.dto.CategoryResponse;
import com.badminton.shop.catalog.entity.Category;
import com.badminton.shop.catalog.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    /** Trả về cây danh mục: chỉ node gốc ở cấp ngoài cùng, con lồng trong "children". */
    public List<CategoryResponse> listTree() {
        List<Category> all = categoryRepository.findAllByOrderBySortOrderAsc();

        Map<Long, List<CategoryResponse>> childrenByParentId = new LinkedHashMap<>();
        Map<Long, CategoryResponse> nodesById = new LinkedHashMap<>();

        // Bước 1: tạo node rỗng (children gán sau) cho từng category
        for (Category category : all) {
            childrenByParentId.put(category.getId(), new ArrayList<>());
        }
        for (Category category : all) {
            List<CategoryResponse> children = childrenByParentId.get(category.getId());
            CategoryResponse node = new CategoryResponse(
                    category.getId(), category.getName(), category.getSlug(), children);
            nodesById.put(category.getId(), node);
        }

        // Bước 2: gắn node vào danh sách con của parent tương ứng
        List<CategoryResponse> roots = new ArrayList<>();
        for (Category category : all) {
            CategoryResponse node = nodesById.get(category.getId());
            Long parentId = category.getParent() != null ? category.getParent().getId() : null;
            if (parentId == null) {
                roots.add(node);
            } else {
                List<CategoryResponse> siblings = childrenByParentId.get(parentId);
                if (siblings != null) {
                    siblings.add(node);
                } else {
                    roots.add(node); // parent không tồn tại trong tập (dữ liệu lỗi) -> coi như gốc
                }
            }
        }
        return roots;
    }

    /**
     * Trả về id của danh mục ứng với {@code slug} kèm TOÀN BỘ id danh mục con cháu.
     * <p>
     * Dùng cho bộ lọc sản phẩm: chọn "Giày cầu lông" phải ra cả giày nam lẫn giày nữ, vì sản
     * phẩm chỉ được gán vào danh mục lá. Trả về danh sách rỗng nếu slug không tồn tại — khi đó
     * ProductService cho ra 0 kết quả, đúng hơn là lờ bộ lọc đi và trả về toàn bộ sản phẩm.
     */
    public List<Long> collectCategoryIdsIncludingDescendants(String slug) {
        Optional<Category> start = categoryRepository.findBySlug(slug);
        if (start.isEmpty()) {
            return List.of();
        }

        // Gom sẵn con theo parentId để duyệt cây bằng 1 lần đọc bảng, không đệ quy query.
        Map<Long, List<Long>> childIdsByParentId = new LinkedHashMap<>();
        for (Category category : categoryRepository.findAllByOrderBySortOrderAsc()) {
            Long parentId = category.getParent() != null ? category.getParent().getId() : null;
            if (parentId != null) {
                childIdsByParentId.computeIfAbsent(parentId, k -> new ArrayList<>()).add(category.getId());
            }
        }

        List<Long> result = new ArrayList<>();
        Deque<Long> pending = new ArrayDeque<>();
        pending.push(start.get().getId());
        while (!pending.isEmpty()) {
            Long current = pending.pop();
            // Chặn lặp vô hạn nếu dữ liệu có vòng parent (không nên xảy ra, nhưng rẻ để phòng).
            if (result.contains(current)) {
                continue;
            }
            result.add(current);
            childIdsByParentId.getOrDefault(current, List.of()).forEach(pending::push);
        }
        return result;
    }
}
