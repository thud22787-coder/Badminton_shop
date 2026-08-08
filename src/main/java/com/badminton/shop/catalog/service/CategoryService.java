package com.badminton.shop.catalog.service;

import com.badminton.shop.catalog.dto.CategoryResponse;
import com.badminton.shop.catalog.entity.Category;
import com.badminton.shop.catalog.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
}
