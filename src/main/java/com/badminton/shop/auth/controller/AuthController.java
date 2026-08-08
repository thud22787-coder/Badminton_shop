package com.badminton.shop.auth.controller;

import com.badminton.shop.auth.dto.AuthResponse;
import com.badminton.shop.auth.dto.LoginRequest;
import com.badminton.shop.auth.dto.RefreshRequest;
import com.badminton.shop.auth.dto.RegisterRequest;
import com.badminton.shop.auth.dto.TokenPairResponse;
import com.badminton.shop.auth.service.AuthService;
import com.badminton.shop.common.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Khớp docs/API.md § 1. Auth. */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenPairResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.ok(authService.refresh(request.refreshToken()));
    }

    /**
     * Hệ thống dùng JWT stateless nên "đăng xuất" nghĩa là client tự xóa token.
     * TODO (khi cần thu hồi token tức thời): thêm Redis blacklist theo `jti`.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().build();
    }
}
