package com.badminton.shop.payment.service;

import com.badminton.shop.common.exception.AppException;
import com.badminton.shop.order.entity.Order;
import com.badminton.shop.order.entity.OrderStatus;
import com.badminton.shop.order.repository.OrderRepository;
import com.badminton.shop.payment.entity.Payment;
import com.badminton.shop.payment.entity.PaymentMethod;
import com.badminton.shop.payment.entity.PaymentStatus;
import com.badminton.shop.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    /** Mã phản hồi IPN theo đúng chuẩn tài liệu VNPay — VNPay dựa vào đây để biết có cần gửi lại IPN không. */
    private static final String RSP_SUCCESS = "00";
    private static final String RSP_ORDER_NOT_FOUND = "01";
    private static final String RSP_ORDER_ALREADY_CONFIRMED = "02";
    private static final String RSP_INVALID_AMOUNT = "04";
    private static final String RSP_INVALID_SIGNATURE = "97";
    private static final String RSP_UNKNOWN_ERROR = "99";

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final VNPayService vnPayService;

    /** Tạo payment attempt MỚI cho đơn đang PENDING (link cũ hết hạn / muốn thử lại). */
    @Transactional
    public String createPaymentUrl(Long userId, String orderCode, String clientIp) {
        Order order = orderRepository.findByOrderCodeAndUserId(orderCode, userId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy đơn hàng: " + orderCode));

        if (order.getStatus() != OrderStatus.PENDING) {
            throw AppException.businessRule("Đơn hàng không ở trạng thái chờ thanh toán");
        }

        Payment payment = paymentRepository.save(Payment.builder()
                .order(order)
                .method(PaymentMethod.VNPAY)
                .status(PaymentStatus.PENDING)
                .amount(order.getTotalAmount())
                .build());

        String txnRef = order.getOrderCode() + "-" + payment.getId();
        payment.setTransactionId(txnRef);

        return vnPayService.buildPaymentUrl(
                txnRef, order.getTotalAmount(), "Thanh toan don hang " + order.getOrderCode(), clientIp);
    }

    /**
     * Return URL chỉ dùng để HIỂN THỊ kết quả cho người dùng — KHÔNG cập nhật trạng thái
     * đơn/thanh toán ở đây (nguồn xác thực duy nhất là IPN, vì return có thể bị bỏ qua
     * nếu người dùng đóng trình duyệt trước khi redirect về).
     *
     * @return true nếu chữ ký hợp lệ VÀ vnp_ResponseCode == "00"
     */
    public boolean isReturnSuccessful(Map<String, String> params) {
        if (!vnPayService.verifySignature(params)) {
            log.warn("VNPay return: chữ ký không hợp lệ, txnRef={}", params.get("vnp_TxnRef"));
            return false;
        }
        return "00".equals(params.get("vnp_ResponseCode"));
    }

    /** Webhook server-to-server — nguồn xác thực DUY NHẤT để cập nhật payments/orders. */
    @Transactional
    public Map<String, String> handleIpn(Map<String, String> params) {
        if (!vnPayService.verifySignature(params)) {
            log.warn("VNPay IPN: chữ ký không hợp lệ, txnRef={}", params.get("vnp_TxnRef"));
            return response(RSP_INVALID_SIGNATURE, "Invalid signature");
        }

        String txnRef = params.get("vnp_TxnRef");
        Payment payment = paymentRepository.findByTransactionId(txnRef).orElse(null);
        if (payment == null) {
            log.warn("VNPay IPN: không tìm thấy payment với txnRef={}", txnRef);
            return response(RSP_ORDER_NOT_FOUND, "Order not found");
        }

        BigDecimal ipnAmount = new BigDecimal(params.get("vnp_Amount")).divide(BigDecimal.valueOf(100));
        if (ipnAmount.compareTo(payment.getAmount()) != 0) {
            log.warn("VNPay IPN: sai số tiền, txnRef={}, expected={}, got={}", txnRef, payment.getAmount(), ipnAmount);
            return response(RSP_INVALID_AMOUNT, "Invalid amount");
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            // Đã xử lý trước đó (VNPay có thể gửi IPN trùng lặp) -> xác nhận lại, không xử lý 2 lần.
            return response(RSP_ORDER_ALREADY_CONFIRMED, "Order already confirmed");
        }

        try {
            boolean success = "00".equals(params.get("vnp_ResponseCode"));
            Order order = payment.getOrder();

            if (success) {
                payment.setStatus(PaymentStatus.SUCCESS);
                payment.setPaidAt(Instant.now());
                if (order.getStatus() == OrderStatus.PENDING) {
                    order.setStatus(OrderStatus.PAID);
                } else {
                    // VD: khách hủy đơn (kho đã hoàn) đúng lúc VNPay xác nhận tiền đã trả.
                    // Tiền là có thật (payment vẫn SUCCESS) nhưng order không lên PAID -> phải
                    // hoàn tiền thủ công, không được để lặng lẽ trôi qua.
                    log.error("VNPay IPN: nhận thanh toán THÀNH CÔNG cho đơn KHÔNG ở trạng thái PENDING "
                                    + "- CẦN HOÀN TIỀN THỦ CÔNG. orderCode={}, orderStatus={}, txnRef={}, amount={}",
                            order.getOrderCode(), order.getStatus(), txnRef, ipnAmount);
                }
            } else {
                payment.setStatus(PaymentStatus.FAILED);
            }
            return response(RSP_SUCCESS, "Confirm Success");
        } catch (Exception ex) {
            log.error("VNPay IPN: lỗi xử lý txnRef={}", txnRef, ex);
            return response(RSP_UNKNOWN_ERROR, "Unknown error");
        }
    }

    private Map<String, String> response(String code, String message) {
        return Map.of("RspCode", code, "Message", message);
    }
}
