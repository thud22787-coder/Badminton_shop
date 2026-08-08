package com.badminton.shop.catalog.mapper;

import com.badminton.shop.catalog.dto.*;
import com.badminton.shop.catalog.entity.Product;
import com.badminton.shop.catalog.entity.ProductImage;
import org.springframework.stereotype.Component;

import java.util.Comparator;

@Component
public class ProductMapper {

    public ProductSummaryResponse toSummary(Product product) {
        return new ProductSummaryResponse(
                product.getId(),
                product.getName(),
                product.getSlug(),
                BrandRef.from(product.getBrand()),
                product.getBasePrice(),
                product.getSalePrice(),
                product.getRatingAvg(),
                product.getRatingCount(),
                findPrimaryImageUrl(product),
                product.getStatus());
    }

    public ProductDetailResponse toDetail(Product product) {
        return new ProductDetailResponse(
                product.getId(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                BrandRef.from(product.getBrand()),
                CategoryRef.from(product.getCategory()),
                product.getBasePrice(),
                product.getSalePrice(),
                product.getRatingAvg(),
                product.getRatingCount(),
                product.getStatus(),
                product.getAttributes().stream().map(ProductAttributeResponse::from).toList(),
                product.getVariants().stream().map(ProductVariantResponse::from).toList(),
                product.getImages().stream()
                        .sorted(Comparator.comparingInt(ProductImage::getSortOrder))
                        .map(ProductImageResponse::from)
                        .toList());
    }

    private String findPrimaryImageUrl(Product product) {
        return product.getImages().stream()
                .filter(ProductImage::isPrimary)
                .findFirst()
                .or(() -> product.getImages().stream()
                        .min(Comparator.comparingInt(ProductImage::getSortOrder)))
                .map(ProductImage::getUrl)
                .orElse(null);
    }
}
