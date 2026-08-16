package com.badminton.shop.payment.service;

import com.badminton.shop.payment.config.VNPayProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Chữ ký HMAC-SHA512 là ranh giới tin cậy với VNPay: ký sai thì không thanh toán được,
 * verify sai thì kẻ xấu tự tạo được callback "đã thanh toán". Test round-trip build URL ->
 * verify, cộng các trường hợp chữ ký hỏng phải bị từ chối.
 */
class VNPayServiceTest {

    private VNPayService vnPayService;

    @BeforeEach
    void setUp() {
        VNPayProperties properties = new VNPayProperties();
        properties.setTmnCode("TESTTMN01");
        properties.setHashSecret("TESTHASHSECRET0123456789");
        properties.setPayUrl("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        properties.setReturnUrl("http://localhost:8080/api/v1/payments/vnpay/return");

        vnPayService = new VNPayService(properties);
    }

    /** Tách query string của URL thanh toán thành map param đã url-decode, giống lúc VNPay gọi lại. */
    private static Map<String, String> paramsOf(String paymentUrl) {
        Map<String, String> params = new HashMap<>();
        String query = paymentUrl.substring(paymentUrl.indexOf('?') + 1);
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            params.put(URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8),
                    URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8));
        }
        return params;
    }

    @Test
    @DisplayName("Chữ ký tự sinh phải tự verify được (round-trip)")
    void chuKyTuSinhPhaiTuVerifyDuoc() {
        String url = vnPayService.buildPaymentUrl(
                "BMT-20260809-00001-1", new BigDecimal("2890000"), "Thanh toan don hang", "127.0.0.1");

        assertThat(vnPayService.verifySignature(paramsOf(url))).isTrue();
    }

    @Test
    @DisplayName("Số tiền gửi VNPay phải nhân 100 và không có phần thập phân")
    void soTienPhaiNhan100() {
        String url = vnPayService.buildPaymentUrl(
                "BMT-20260809-00001-1", new BigDecimal("2890000"), "Thanh toan don hang", "127.0.0.1");

        // VNPay tính bằng đơn vị nhỏ nhất: 2.890.000đ -> "289000000"
        assertThat(paramsOf(url).get("vnp_Amount")).isEqualTo("289000000");
    }

    @Test
    @DisplayName("Sửa số tiền sau khi ký thì chữ ký phải bị từ chối")
    void suaSoTienSauKhiKyThiBiTuChoi() {
        String url = vnPayService.buildPaymentUrl(
                "BMT-20260809-00001-1", new BigDecimal("2890000"), "Thanh toan don hang", "127.0.0.1");

        Map<String, String> tampered = paramsOf(url);
        tampered.put("vnp_Amount", "100");   // kẻ xấu hạ số tiền xuống 1đ

        assertThat(vnPayService.verifySignature(tampered)).isFalse();
    }

    @Test
    @DisplayName("Thiếu hoặc sai vnp_SecureHash đều bị từ chối")
    void thieuHoacSaiChuKyDeuBiTuChoi() {
        String url = vnPayService.buildPaymentUrl(
                "BMT-20260809-00001-1", new BigDecimal("2890000"), "Thanh toan don hang", "127.0.0.1");

        Map<String, String> missing = paramsOf(url);
        missing.remove("vnp_SecureHash");
        assertThat(vnPayService.verifySignature(missing)).isFalse();

        Map<String, String> wrong = paramsOf(url);
        wrong.put("vnp_SecureHash", "deadbeef");
        assertThat(vnPayService.verifySignature(wrong)).isFalse();
    }

    @Test
    @DisplayName("Chữ ký hợp lệ nhưng viết HOA vẫn chấp nhận (VNPay không nhất quán hoa/thường)")
    void chuKyVietHoaVanChapNhan() {
        String url = vnPayService.buildPaymentUrl(
                "BMT-20260809-00001-1", new BigDecimal("2890000"), "Thanh toan don hang", "127.0.0.1");

        Map<String, String> upperCased = paramsOf(url);
        upperCased.put("vnp_SecureHash", upperCased.get("vnp_SecureHash").toUpperCase());

        assertThat(vnPayService.verifySignature(upperCased)).isTrue();
    }
}
