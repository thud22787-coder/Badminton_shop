package com.badminton.shop.payment.controller;

import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.common.security.UserPrincipal;
import com.badminton.shop.payment.dto.CreatePaymentUrlRequest;
import com.badminton.shop.payment.dto.PaymentUrlResponse;
import com.badminton.shop.payment.service.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Map;

/** Khớp docs/API.md § 6. Payments. */
@RestController
@RequestMapping("/api/v1/payments/vnpay")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @Value("${app.frontend.base-url}")
    private String frontendBaseUrl;

    /** 🔐 Tạo lại URL thanh toán cho đơn PENDING. */
    @PostMapping("/create")
    public ApiResponse<PaymentUrlResponse> create(@AuthenticationPrincipal UserPrincipal principal,
                                                   @Valid @RequestBody CreatePaymentUrlRequest request,
                                                   HttpServletRequest httpRequest) {
        String url = paymentService.createPaymentUrl(principal.getId(), request.orderCode(), clientIp(httpRequest));
        return ApiResponse.ok(new PaymentUrlResponse(url));
    }

    /** 🔓 Người dùng được VNPay redirect về sau khi thanh toán — chỉ hiển thị kết quả. */
    @GetMapping("/return")
    public ResponseEntity<Void> returnFromVnpay(@RequestParam Map<String, String> params) {
        boolean success = paymentService.isReturnSuccessful(params);
        String status = success ? "success" : "failed";

        URI redirectUri = UriComponentsBuilder.fromUriString(frontendBaseUrl)
                .path("/checkout/result")
                .queryParam("status", status)
                .queryParamIfPresent("orderCode",
                        java.util.Optional.ofNullable(extractOrderCode(params.get("vnp_TxnRef"))))
                .build()
                .toUri();

        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, redirectUri.toString())
                .build();
    }

    /**
     * 🔓 Webhook server-to-server — nguồn xác thực duy nhất để cập nhật trạng thái đơn/thanh toán.
     * VNPay gọi IPN bằng GET (query string), không phải POST — phải nhận cả hai.
     */
    @RequestMapping(value = "/ipn", method = { RequestMethod.GET, RequestMethod.POST })
    public Map<String, String> ipn(@RequestParam Map<String, String> params) {
        return paymentService.handleIpn(params);
    }

    /** vnp_TxnRef có dạng "{orderCode}-{paymentId}" -> tách lại orderCode để hiển thị cho người dùng. */
    private String extractOrderCode(String txnRef) {
        if (txnRef == null) {
            return null;
        }
        int lastDash = txnRef.lastIndexOf('-');
        return lastDash > 0 ? txnRef.substring(0, lastDash) : txnRef;
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
