package com.badminton.shop.user.controller;

import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.common.security.UserPrincipal;
import com.badminton.shop.user.dto.AddressRequest;
import com.badminton.shop.user.dto.AddressResponse;
import com.badminton.shop.user.dto.UpdateProfileRequest;
import com.badminton.shop.user.dto.UserProfileResponse;
import com.badminton.shop.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Khớp docs/API.md § 2. User & Addresses. Mọi endpoint yêu cầu đăng nhập (🔐). */
@RestController
@RequestMapping("/api/v1/users/me")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public ApiResponse<UserProfileResponse> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(userService.getProfile(principal.getId()));
    }

    @PutMapping
    public ApiResponse<UserProfileResponse> updateProfile(@AuthenticationPrincipal UserPrincipal principal,
                                                            @Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok(userService.updateProfile(principal.getId(), request));
    }

    @GetMapping("/addresses")
    public ApiResponse<List<AddressResponse>> listAddresses(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(userService.listAddresses(principal.getId()));
    }

    @PostMapping("/addresses")
    public ResponseEntity<ApiResponse<AddressResponse>> createAddress(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AddressRequest request) {
        AddressResponse response = userService.createAddress(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PutMapping("/addresses/{id}")
    public ApiResponse<AddressResponse> updateAddress(@AuthenticationPrincipal UserPrincipal principal,
                                                        @PathVariable Long id,
                                                        @Valid @RequestBody AddressRequest request) {
        return ApiResponse.ok(userService.updateAddress(principal.getId(), id, request));
    }

    @DeleteMapping("/addresses/{id}")
    public ResponseEntity<Void> deleteAddress(@AuthenticationPrincipal UserPrincipal principal,
                                               @PathVariable Long id) {
        userService.deleteAddress(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
