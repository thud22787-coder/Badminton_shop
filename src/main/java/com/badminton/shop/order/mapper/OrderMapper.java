package com.badminton.shop.order.mapper;

import com.badminton.shop.order.dto.OrderDetailResponse;
import com.badminton.shop.order.dto.OrderItemResponse;
import com.badminton.shop.order.dto.PaymentInfoResponse;
import com.badminton.shop.order.dto.ShippingAddressResponse;
import com.badminton.shop.order.entity.Order;
import com.badminton.shop.payment.entity.Payment;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    /**
     * @param paymentUrl chỉ khác null ngay sau khi tạo đơn hoặc gọi /payments/vnpay/create;
     *                   các lần GET chi tiết đơn sau đó không tự regenerate URL (tránh cấp
     *                   nhiều URL còn hiệu lực cho cùng 1 payment attempt).
     */
    public OrderDetailResponse toDetail(Order order, String paymentUrl) {
        Payment latestPayment = order.getLatestPayment();
        return new OrderDetailResponse(
                order.getId(),
                order.getOrderCode(),
                order.getStatus(),
                order.getSubtotalAmount(),
                order.getShippingFee(),
                order.getTotalAmount(),
                order.getItems().stream().map(OrderItemResponse::from).toList(),
                ShippingAddressResponse.from(order.getShippingAddress()),
                latestPayment != null ? PaymentInfoResponse.of(latestPayment, paymentUrl) : null,
                order.getCreatedAt());
    }
}
