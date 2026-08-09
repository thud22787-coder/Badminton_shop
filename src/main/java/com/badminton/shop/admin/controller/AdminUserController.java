package com.badminton.shop.admin.controller;

import com.badminton.shop.admin.dto.AdminUserResponse;
import com.badminton.shop.admin.dto.UpdateUserRoleRequest;
import com.badminton.shop.admin.dto.UpdateUserStatusRequest;
import com.badminton.shop.admin.service.AdminUserService;
import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.common.dto.PageResponse;
import com.badminton.shop.common.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Khớp docs/API.md § 9.4 Admin — Users. 👑 CHỈ ADMIN (ADR-015). */
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    public ApiResponse<PageResponse<AdminUserResponse>> list(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(adminUserService.list(q, safePage, safeSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<AdminUserResponse> getById(@PathVariable Long id) {
        return ApiResponse.ok(adminUserService.getById(id));
    }

    @PatchMapping("/{id}/role")
    public ApiResponse<AdminUserResponse> updateRole(@AuthenticationPrincipal UserPrincipal principal,
                                                       @PathVariable Long id,
                                                       @Valid @RequestBody UpdateUserRoleRequest request) {
        return ApiResponse.ok(adminUserService.updateRole(principal.getId(), id, request.role()));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<AdminUserResponse> updateStatus(@AuthenticationPrincipal UserPrincipal principal,
                                                         @PathVariable Long id,
                                                         @Valid @RequestBody UpdateUserStatusRequest request) {
        return ApiResponse.ok(adminUserService.updateStatus(principal.getId(), id, request.active()));
    }
}
