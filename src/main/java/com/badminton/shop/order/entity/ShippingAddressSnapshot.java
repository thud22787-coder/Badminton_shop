package com.badminton.shop.order.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * Snapshot địa chỉ giao hàng tại thời điểm đặt — lưu dạng JSON trong orders.shipping_address
 * (xem V4__orders_payments.sql). Là POJO thường (không phải record) để Hibernate's JSON
 * format mapper (dựa trên Jackson) (de)serialize được dễ dàng.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ShippingAddressSnapshot implements Serializable {
    private String recipientName;
    private String phone;
    private String province;
    private String district;
    private String ward;
    private String street;
}
