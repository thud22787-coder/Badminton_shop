package com.badminton.shop.catalog.util;

import com.badminton.shop.catalog.entity.Product;
import com.badminton.shop.catalog.entity.ProductImage;

import java.util.Comparator;

/** Chọn ảnh đại diện của sản phẩm: ưu tiên ảnh is_primary=true, nếu không có thì ảnh sort_order nhỏ nhất. */
public final class ImageResolver {

    private ImageResolver() {
    }

    public static String primaryImageUrl(Product product) {
        return product.getImages().stream()
                .filter(ProductImage::isPrimary)
                .findFirst()
                .or(() -> product.getImages().stream()
                        .min(Comparator.comparingInt(ProductImage::getSortOrder)))
                .map(ProductImage::getUrl)
                .orElse(null);
    }
}
