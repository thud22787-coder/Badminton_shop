package com.badminton.shop.auth.service;

import com.badminton.shop.auth.dto.AuthResponse;
import com.badminton.shop.auth.dto.LoginRequest;
import com.badminton.shop.auth.dto.RegisterRequest;
import com.badminton.shop.auth.dto.TokenPairResponse;
import com.badminton.shop.auth.dto.UserSummaryResponse;
import com.badminton.shop.common.exception.AppException;
import com.badminton.shop.common.exception.ErrorCode;
import com.badminton.shop.common.security.JwtService;
import com.badminton.shop.common.security.UserPrincipal;
import com.badminton.shop.user.entity.Role;
import com.badminton.shop.user.entity.User;
import com.badminton.shop.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw AppException.conflict("Email đã được sử dụng");
        }

        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .phone(blankToNull(request.phone()))
                .role(Role.CUSTOMER)
                .active(true)
                .build();
        user = userRepository.save(user);

        return buildAuthResponse(new UserPrincipal(user));
    }

    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        } catch (BadCredentialsException ex) {
            throw new AppException(ErrorCode.UNAUTHENTICATED, "Email hoặc mật khẩu không đúng");
        }

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED, "Email hoặc mật khẩu không đúng"));

        return buildAuthResponse(new UserPrincipal(user));
    }

    public TokenPairResponse refresh(String refreshToken) {
        if (!jwtService.isValid(refreshToken) || !jwtService.isRefreshToken(refreshToken)) {
            throw new AppException(ErrorCode.UNAUTHENTICATED, "Refresh token không hợp lệ hoặc đã hết hạn");
        }

        String email = jwtService.extractEmail(refreshToken);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED, "Người dùng không tồn tại"));
        if (!user.isActive()) {
            throw new AppException(ErrorCode.UNAUTHENTICATED, "Tài khoản đã bị khóa");
        }

        UserPrincipal principal = new UserPrincipal(user);
        return new TokenPairResponse(
                jwtService.generateAccessToken(principal),
                jwtService.generateRefreshToken(principal),
                jwtService.getAccessTokenExpirationSeconds());
    }

    private AuthResponse buildAuthResponse(UserPrincipal principal) {
        String accessToken = jwtService.generateAccessToken(principal);
        String refreshToken = jwtService.generateRefreshToken(principal);
        return new AuthResponse(
                UserSummaryResponse.from(principal.getUser()),
                accessToken,
                refreshToken,
                jwtService.getAccessTokenExpirationSeconds());
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }
}
