package com.badminton.shop.admin.service;

import com.badminton.shop.admin.dto.AdminUserResponse;
import com.badminton.shop.common.dto.PageResponse;
import com.badminton.shop.common.exception.AppException;
import com.badminton.shop.order.repository.OrderRepository;
import com.badminton.shop.user.entity.Role;
import com.badminton.shop.user.entity.User;
import com.badminton.shop.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Quản lý người dùng phía admin — 👑 CHỈ ADMIN (ADR-015).
 *
 * LƯU Ý QUAN TRỌNG về khóa tài khoản: hệ thống dùng JWT stateless không có cơ chế thu hồi
 * token (xem ARCHITECTURE.md § Authentication). Khóa tài khoản chặn được:
 * - lần đăng nhập sau (DaoAuthenticationProvider kiểm UserPrincipal.isEnabled()),
 * - và việc làm mới token (AuthService.refresh kiểm isActive).
 * Access token đã cấp vẫn dùng được tới khi hết hạn (mặc định 1 giờ). Đây KHÔNG phải
 * "khóa tức thì" — phải nói đúng như vậy trong tài liệu API.
 */
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> list(String keyword, int page, int size) {
        String pattern = (keyword == null || keyword.isBlank())
                ? null
                : "%" + keyword.trim().toLowerCase() + "%";

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<User> result = userRepository.search(pattern, pageable);
        return PageResponse.from(result.map(AdminUserResponse::from));
    }

    @Transactional(readOnly = true)
    public AdminUserResponse getById(Long id) {
        User user = findUserOrThrow(id);
        return AdminUserResponse.of(user, orderRepository.countByUserId(id));
    }

    @Transactional
    public AdminUserResponse updateRole(Long actorId, Long targetId, Role role) {
        if (actorId.equals(targetId)) {
            throw AppException.businessRule("Không thể tự đổi role của chính mình");
        }
        User user = findUserOrThrow(targetId);
        user.setRole(role);
        return AdminUserResponse.from(user);
    }

    @Transactional
    public AdminUserResponse updateStatus(Long actorId, Long targetId, boolean active) {
        if (actorId.equals(targetId)) {
            throw AppException.businessRule("Không thể tự khóa tài khoản của chính mình");
        }
        User user = findUserOrThrow(targetId);
        user.setActive(active);
        return AdminUserResponse.from(user);
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy người dùng id=" + id));
    }
}
