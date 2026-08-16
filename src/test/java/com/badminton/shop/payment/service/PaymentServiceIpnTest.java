package com.badminton.shop.payment.service;

import com.badminton.shop.order.entity.Order;
import com.badminton.shop.order.entity.OrderStatus;
import com.badminton.shop.order.entity.ShippingAddressSnapshot;
import com.badminton.shop.order.repository.OrderRepository;
import com.badminton.shop.payment.config.VNPayProperties;
import com.badminton.shop.payment.entity.Payment;
import com.badminton.shop.payment.entity.PaymentMethod;
import com.badminton.shop.payment.entity.PaymentStatus;
import com.badminton.shop.payment.repository.PaymentRepository;
import com.badminton.shop.user.entity.Role;
import com.badminton.shop.user.entity.User;
import com.badminton.shop.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * IPN là nguồn xác thực DUY NHẤT để đổi trạng thái thanh toán (ADR-011), nên nó phải:
 * idempotent (VNPay gửi lại nhiều lần), từ chối sai số tiền, và không bao giờ âm thầm
 * lật đơn đã hủy thành đã trả tiền.
 *
 * KHÔNG dùng @Transactional ở tầng test vì handleIpn() có @Transactional riêng và test cần
 * đọc lại trạng thái đã COMMIT thật; đổi lại phải tự dọn dữ liệu trong @AfterEach.
 */
@SpringBootTest
@ActiveProfiles("test")
class PaymentServiceIpnTest {

    private static final BigDecimal AMOUNT = new BigDecimal("2890000");

    @Autowired private PaymentService paymentService;
    @Autowired private OrderRepository orderRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private VNPayProperties vnPayProperties;

    private User user;
    private Order order;
    private Payment payment;

    @BeforeEach
    void setUp() {
        String unique = UUID.randomUUID().toString().substring(0, 8);

        user = userRepository.save(User.builder()
                .email("ipn-test-" + unique + "@example.com")
                .passwordHash("$2a$10$khong-phai-hash-that-chi-dung-cho-test")
                .fullName("IPN Test")
                .role(Role.CUSTOMER)
                .active(true)
                .build());

        order = orderRepository.save(Order.builder()
                .user(user)
                .orderCode("TEST-" + unique)
                .status(OrderStatus.PENDING)
                .subtotalAmount(AMOUNT)
                .shippingFee(BigDecimal.ZERO)
                .totalAmount(AMOUNT)
                .shippingAddress(new ShippingAddressSnapshot(
                        "Nguoi Nhan", "0900000000", "Ha Noi", "Cau Giay", "Dich Vong", "1 Test"))
                .build());

        payment = paymentRepository.save(Payment.builder()
                .order(order)
                .method(PaymentMethod.VNPAY)
                .status(PaymentStatus.PENDING)
                .amount(AMOUNT)
                .transactionId(order.getOrderCode() + "-1")
                .build());
    }

    @AfterEach
    void tearDown() {
        paymentRepository.deleteAll(paymentRepository.findByTransactionId(payment.getTransactionId()).stream().toList());
        orderRepository.delete(order);
        userRepository.delete(user);
    }

    /** Dựng bộ param IPN có chữ ký HỢP LỆ, ký đúng cách VNPayService verify. */
    private Map<String, String> validIpnParams(String responseCode, String amountInSmallestUnit) {
        TreeMap<String, String> params = new TreeMap<>();
        params.put("vnp_Amount", amountInSmallestUnit);
        params.put("vnp_ResponseCode", responseCode);
        params.put("vnp_TmnCode", vnPayProperties.getTmnCode());
        params.put("vnp_TxnRef", payment.getTransactionId());

        StringBuilder hashData = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (hashData.length() > 0) {
                hashData.append('&');
            }
            hashData.append(entry.getKey()).append('=')
                    .append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
        }

        Map<String, String> result = new HashMap<>(params);
        result.put("vnp_SecureHash", hmacSHA512(vnPayProperties.getHashSecret(), hashData.toString()));
        return result;
    }

    private static String hmacSHA512(String key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            StringBuilder hex = new StringBuilder();
            for (byte b : mac.doFinal(data.getBytes(StandardCharsets.UTF_8))) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private PaymentStatus reloadPaymentStatus() {
        return paymentRepository.findById(payment.getId()).orElseThrow().getStatus();
    }

    private OrderStatus reloadOrderStatus() {
        return orderRepository.findById(order.getId()).orElseThrow().getStatus();
    }

    @Test
    @DisplayName("IPN thành công: payment -> SUCCESS, order -> PAID, trả RspCode 00")
    void ipnThanhCongThiCapNhatDonVaThanhToan() {
        Map<String, String> response = paymentService.handleIpn(validIpnParams("00", "289000000"));

        assertThat(response.get("RspCode")).isEqualTo("00");
        assertThat(reloadPaymentStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(reloadOrderStatus()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    @DisplayName("IPN gửi lại lần 2 (idempotent): trả RspCode 02, KHÔNG xử lý lại")
    void ipnGuiLaiLanHaiKhongXuLyLai() {
        paymentService.handleIpn(validIpnParams("00", "289000000"));
        Payment sauLan1 = paymentRepository.findById(payment.getId()).orElseThrow();

        Map<String, String> lan2 = paymentService.handleIpn(validIpnParams("00", "289000000"));

        assertThat(lan2.get("RspCode")).isEqualTo("02");
        Payment sauLan2 = paymentRepository.findById(payment.getId()).orElseThrow();
        assertThat(sauLan2.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(sauLan2.getPaidAt())
                .as("thời điểm trả tiền không được ghi đè bởi IPN trùng lặp")
                .isEqualTo(sauLan1.getPaidAt());
    }

    @Test
    @DisplayName("Chữ ký sai: từ chối bằng RspCode 97, không đụng vào DB")
    void chuKySaiThiTuChoi() {
        Map<String, String> params = validIpnParams("00", "289000000");
        params.put("vnp_SecureHash", "deadbeef");

        assertThat(paymentService.handleIpn(params).get("RspCode")).isEqualTo("97");
        assertThat(reloadPaymentStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(reloadOrderStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    @DisplayName("Số tiền không khớp: từ chối bằng RspCode 04, không đánh dấu đã trả tiền")
    void soTienKhongKhopThiTuChoi() {
        // Chữ ký hợp lệ nhưng số tiền chỉ 1.000đ thay vì 2.890.000đ
        Map<String, String> params = validIpnParams("00", "100000");

        assertThat(paymentService.handleIpn(params).get("RspCode")).isEqualTo("04");
        assertThat(reloadPaymentStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(reloadOrderStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    @DisplayName("Thanh toán thất bại phía VNPay: payment -> FAILED, order vẫn PENDING")
    void thanhToanThatBaiThiDonVanChoThanhToan() {
        Map<String, String> response = paymentService.handleIpn(validIpnParams("24", "289000000"));

        assertThat(response.get("RspCode")).isEqualTo("00");   // đã nhận và xử lý xong thông báo
        assertThat(reloadPaymentStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(reloadOrderStatus())
                .as("đơn vẫn chờ thanh toán để khách thử lại, không bị hủy")
                .isEqualTo(OrderStatus.PENDING);
    }

    @Test
    @DisplayName("Tiền về cho đơn ĐÃ HỦY: ghi nhận payment SUCCESS nhưng KHÔNG lật đơn sang PAID")
    void tienVeChoDonDaHuyThiKhongLatDonSangPaid() {
        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.saveAndFlush(order);

        Map<String, String> response = paymentService.handleIpn(validIpnParams("00", "289000000"));

        assertThat(response.get("RspCode")).isEqualTo("00");
        assertThat(reloadPaymentStatus())
                .as("tiền là có thật nên vẫn ghi nhận SUCCESS")
                .isEqualTo(PaymentStatus.SUCCESS);
        assertThat(reloadOrderStatus())
                .as("đơn đã hủy KHÔNG được tự sống lại thành PAID")
                .isEqualTo(OrderStatus.CANCELLED);
        // Trường hợp này PaymentService ghi log.error yêu cầu hoàn tiền thủ công.
    }
}
