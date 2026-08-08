package com.badminton.shop.payment.service;

import com.badminton.shop.payment.config.VNPayProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Tích hợp cổng thanh toán VNPay theo chuẩn tài liệu tích hợp của VNPay
 * (https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html):
 * build URL thanh toán và verify chữ ký HMAC-SHA512 cho cả return-URL lẫn IPN.
 */
@Service
@RequiredArgsConstructor
public class VNPayService {

    private static final DateTimeFormatter VNP_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final VNPayProperties properties;

    /**
     * @param txnRef    mã tham chiếu giao dịch, DUY NHẤT cho mỗi payment attempt
     *                  (không phải orderCode — 1 đơn có thể có nhiều attempt)
     * @param amount    số tiền VND (chưa nhân 100 — VNPay yêu cầu đơn vị là "phần trăm đồng")
     * @param orderInfo mô tả đơn hàng — chỉ dùng ký tự ASCII, tránh lỗi encode phía VNPay
     * @param clientIp  IP người dùng thực hiện thanh toán
     */
    public String buildPaymentUrl(String txnRef, BigDecimal amount, String orderInfo, String clientIp) {
        SortedMap<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", properties.getTmnCode());
        params.put("vnp_Amount", amount.multiply(BigDecimal.valueOf(100)).toBigInteger().toString());
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", txnRef);
        params.put("vnp_OrderInfo", orderInfo);
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", properties.getReturnUrl());
        params.put("vnp_IpAddr", clientIp);
        params.put("vnp_CreateDate", LocalDateTime.now().format(VNP_DATE_FORMAT));

        String query = buildEncodedQuery(params);
        String secureHash = hmacSHA512(properties.getHashSecret(), buildHashData(params));
        return properties.getPayUrl() + "?" + query + "&vnp_SecureHash=" + secureHash;
    }

    /**
     * Verify chữ ký nhận được từ VNPay (dùng chung cho GET /return và POST /ipn).
     * @param params toàn bộ query param VNPay gửi về (bao gồm cả vnp_SecureHash)
     */
    public boolean verifySignature(Map<String, String> params) {
        String receivedHash = params.get("vnp_SecureHash");
        if (receivedHash == null || receivedHash.isBlank()) {
            return false;
        }

        SortedMap<String, String> toVerify = new TreeMap<>(params);
        toVerify.remove("vnp_SecureHash");
        toVerify.remove("vnp_SecureHashType");

        String computedHash = hmacSHA512(properties.getHashSecret(), buildHashData(toVerify));
        return computedHash.equalsIgnoreCase(receivedHash);
    }

    /** hashData KHÔNG url-encode key nhưng CÓ url-encode value (đúng chuẩn VNPay). */
    private String buildHashData(SortedMap<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (var entry : params.entrySet()) {
            if (entry.getValue() == null || entry.getValue().isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(entry.getKey()).append('=').append(urlEncode(entry.getValue()));
        }
        return sb.toString();
    }

    private String buildEncodedQuery(SortedMap<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (var entry : params.entrySet()) {
            if (entry.getValue() == null || entry.getValue().isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(urlEncode(entry.getKey())).append('=').append(urlEncode(entry.getValue()));
        }
        return sb.toString();
    }

    private String urlEncode(String value) {
        return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String hmacSHA512(String secretKey, String data) {
        try {
            Mac hmac512 = Mac.getInstance("HmacSHA512");
            hmac512.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] bytes = hmac512.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("Không thể tạo chữ ký VNPay (HmacSHA512)", e);
        }
    }
}
