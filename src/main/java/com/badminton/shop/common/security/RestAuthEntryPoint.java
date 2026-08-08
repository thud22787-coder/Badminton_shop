package com.badminton.shop.common.security;

import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.common.dto.ErrorBody;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Bắt lỗi 401 xảy ra ở tầng filter (trước khi vào controller) và trả về
 * đúng envelope ApiResponse thay vì trang lỗi mặc định của servlet container.
 */
@Component
@RequiredArgsConstructor
public class RestAuthEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                          AuthenticationException authException) throws IOException, ServletException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        ErrorBody error = ErrorBody.of("UNAUTHENTICATED", "Chưa xác thực hoặc token không hợp lệ");
        objectMapper.writeValue(response.getWriter(), ApiResponse.error(error));
    }
}
