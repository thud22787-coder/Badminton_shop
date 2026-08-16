package com.badminton.shop.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AddressRequest(
        @NotBlank(message = "Tên người nhận không được để trống")
        String recipientName,

        @NotBlank(message = "Số điện thoại không được để trống")
        @Pattern(regexp = "^[0-9+ ]{9,20}$", message = "Số điện thoại không hợp lệ")
        String phone,

        @NotBlank(message = "Tỉnh/thành không được để trống")
        String province,

        @NotBlank(message = "Quận/huyện không được để trống")
        String district,

        @NotBlank(message = "Phường/xã không được để trống")
        String ward,

        @NotBlank(message = "Địa chỉ đường/số nhà không được để trống")
        String street,

        boolean isDefault
) {
}
