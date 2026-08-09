package com.badminton.shop.cart.service;

import com.badminton.shop.cart.dto.AddCartItemRequest;
import com.badminton.shop.cart.dto.CartResponse;
import com.badminton.shop.cart.dto.UpdateCartItemRequest;
import com.badminton.shop.cart.entity.Cart;
import com.badminton.shop.cart.entity.CartItem;
import com.badminton.shop.cart.repository.CartItemRepository;
import com.badminton.shop.cart.repository.CartRepository;
import com.badminton.shop.catalog.entity.ProductStatus;
import com.badminton.shop.catalog.entity.ProductVariant;
import com.badminton.shop.catalog.repository.ProductVariantRepository;
import com.badminton.shop.common.exception.AppException;
import com.badminton.shop.user.entity.User;
import com.badminton.shop.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Giỏ hàng đọc/ghi trực tiếp MySQL (không cache Redis ở Phase 2 — có thể thêm sau
 * khi cần giảm tải, nhưng phải cẩn thận đồng bộ với tồn kho lúc checkout).
 */
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository variantRepository;
    private final UserRepository userRepository;

    /**
     * KHÔNG readOnly: getOrCreateCart() có thể ghi (tạo cart mới cho user chưa từng thêm gì
     * vào giỏ) — readOnly=true sẽ khiến MySQL từ chối INSERT đó (lỗi 1792).
     */
    @Transactional
    public CartResponse getCart(Long userId) {
        return CartResponse.from(getOrCreateCart(userId));
    }

    @Transactional
    public CartResponse addItem(Long userId, AddCartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        ProductVariant variant = findVariantOrThrow(request.variantId());

        CartItem existing = cartItemRepository.findByCartIdAndVariantId(cart.getId(), variant.getId())
                .orElse(null);
        int newQuantity = (existing != null ? existing.getQuantity() : 0) + request.quantity();
        ensureStockAvailable(variant, newQuantity);

        if (existing != null) {
            existing.setQuantity(newQuantity);
        } else {
            // save() trực tiếp (thay vì chỉ thêm vào cart.getItems() rồi trông chờ cascade)
            // để item có ID ngay — cascade chỉ flush lúc commit, DTO build ngay sau đây sẽ
            // đọc phải id=null nếu không làm vậy.
            CartItem newItem = cartItemRepository.save(CartItem.builder()
                    .cart(cart)
                    .variant(variant)
                    .quantity(newQuantity)
                    .build());
            cart.getItems().add(newItem);
        }

        return CartResponse.from(cart);
    }

    @Transactional
    public CartResponse updateItem(Long userId, Long itemId, UpdateCartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = cartItemRepository.findByIdAndCartUserId(itemId, userId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy sản phẩm trong giỏ hàng"));

        if (request.quantity() == 0) {
            cart.getItems().remove(item);
            cartItemRepository.delete(item);
        } else {
            ensureStockAvailable(item.getVariant(), request.quantity());
            item.setQuantity(request.quantity());
        }

        return CartResponse.from(cart);
    }

    @Transactional
    public CartResponse removeItem(Long userId, Long itemId) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = cartItemRepository.findByIdAndCartUserId(itemId, userId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy sản phẩm trong giỏ hàng"));
        cart.getItems().remove(item);
        cartItemRepository.delete(item);
        return CartResponse.from(cart);
    }

    @Transactional
    public void clearCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        cart.getItems().clear();
    }

    private Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> AppException.notFound("Không tìm thấy người dùng"));
            return cartRepository.save(Cart.builder().user(user).build());
        });
    }

    private ProductVariant findVariantOrThrow(Long variantId) {
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy biến thể sản phẩm"));
        // Sản phẩm đã bị admin ẩn (xóa mềm) thì không cho thêm vào giỏ nữa.
        if (variant.getProduct().getStatus() == ProductStatus.HIDDEN) {
            throw AppException.notFound("Sản phẩm không còn được bán");
        }
        return variant;
    }

    private void ensureStockAvailable(ProductVariant variant, int requestedQuantity) {
        if (requestedQuantity > variant.getStockQuantity()) {
            throw AppException.businessRule(
                    "Số lượng vượt quá tồn kho (còn " + variant.getStockQuantity() + " sản phẩm)");
        }
    }
}
