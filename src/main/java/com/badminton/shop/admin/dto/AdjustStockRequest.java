package com.badminton.shop.admin.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Điều chỉnh tồn kho bằng DELTA (+50 nhập hàng, -3 kiểm kê thiếu) chứ không set giá trị
 * tuyệt đối — để 2 admin thao tác đồng thời không ghi đè kết quả của nhau.
 */
public record AdjustStockRequest(
        @NotNull(message = "delta không được để trống")
        Integer delta,

        @Size(max = 255, message = "Lý do tối đa 255 ký tự")
        String reason
) {
}
