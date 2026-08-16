package com.badminton.shop.admin.dto;

import com.badminton.shop.user.entity.Role;
import com.badminton.shop.user.entity.User;

import java.time.Instant;

/**
 * Khớp docs/API.md § 9.4 Admin — Users. KHÔNG bao giờ chứa password_hash.
 * orderCount = null ở danh sách (tránh N+1), chỉ có giá trị ở API chi tiết.
 */
public record AdminUserResponse(
        Long id,
        String email,
        String fullName,
        String phone,
        Role role,
        boolean active,
        Long orderCount,
        Instant createdAt
) {
    public static AdminUserResponse from(User user) {
        return of(user, null);
    }

    public static AdminUserResponse of(User user, Long orderCount) {
        return new AdminUserResponse(
                user.getId(), user.getEmail(), user.getFullName(), user.getPhone(),
                user.getRole(), user.isActive(), orderCount, user.getCreatedAt());
    }
}
