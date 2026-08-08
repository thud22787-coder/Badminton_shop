package com.badminton.shop.cart.controller;

import com.badminton.shop.cart.dto.AddCartItemRequest;
import com.badminton.shop.cart.dto.CartResponse;
import com.badminton.shop.cart.dto.UpdateCartItemRequest;
import com.badminton.shop.cart.service.CartService;
import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.common.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Khớp docs/API.md § 4. Cart. Toàn bộ endpoint yêu cầu đăng nhập (🔐). */
@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ApiResponse<CartResponse> getCart(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(cartService.getCart(principal.getId()));
    }

    @PostMapping("/items")
    public ApiResponse<CartResponse> addItem(@AuthenticationPrincipal UserPrincipal principal,
                                              @Valid @RequestBody AddCartItemRequest request) {
        return ApiResponse.ok(cartService.addItem(principal.getId(), request));
    }

    @PutMapping("/items/{itemId}")
    public ApiResponse<CartResponse> updateItem(@AuthenticationPrincipal UserPrincipal principal,
                                                 @PathVariable Long itemId,
                                                 @Valid @RequestBody UpdateCartItemRequest request) {
        return ApiResponse.ok(cartService.updateItem(principal.getId(), itemId, request));
    }

    @DeleteMapping("/items/{itemId}")
    public ApiResponse<CartResponse> removeItem(@AuthenticationPrincipal UserPrincipal principal,
                                                 @PathVariable Long itemId) {
        return ApiResponse.ok(cartService.removeItem(principal.getId(), itemId));
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart(@AuthenticationPrincipal UserPrincipal principal) {
        cartService.clearCart(principal.getId());
        return ResponseEntity.noContent().build();
    }
}
