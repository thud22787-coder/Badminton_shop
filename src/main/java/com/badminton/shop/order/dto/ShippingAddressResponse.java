package com.badminton.shop.order.dto;

import com.badminton.shop.order.entity.ShippingAddressSnapshot;
import com.badminton.shop.user.entity.Address;

public record ShippingAddressResponse(
        String recipientName,
        String phone,
        String province,
        String district,
        String ward,
        String street
) {
    public static ShippingAddressResponse from(Address address) {
        return new ShippingAddressResponse(
                address.getRecipientName(), address.getPhone(), address.getProvince(),
                address.getDistrict(), address.getWard(), address.getStreet());
    }

    public static ShippingAddressResponse from(ShippingAddressSnapshot snapshot) {
        return new ShippingAddressResponse(
                snapshot.getRecipientName(), snapshot.getPhone(), snapshot.getProvince(),
                snapshot.getDistrict(), snapshot.getWard(), snapshot.getStreet());
    }

    public ShippingAddressSnapshot toSnapshot() {
        return new ShippingAddressSnapshot(recipientName, phone, province, district, ward, street);
    }
}
