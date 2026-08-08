package com.badminton.shop.user.dto;

import com.badminton.shop.user.entity.Address;

/** Khớp docs/API.md § GET /users/me/addresses (camelCase field isDefault). */
public record AddressResponse(
        Long id,
        String recipientName,
        String phone,
        String province,
        String district,
        String ward,
        String street,
        boolean isDefault
) {
    public static AddressResponse from(Address address) {
        return new AddressResponse(
                address.getId(), address.getRecipientName(), address.getPhone(),
                address.getProvince(), address.getDistrict(), address.getWard(),
                address.getStreet(), address.isDefault());
    }
}
