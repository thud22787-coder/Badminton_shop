package com.badminton.shop.common.config;

import com.badminton.shop.common.security.JwtAuthenticationFilter;
import com.badminton.shop.common.security.RestAccessDeniedHandler;
import com.badminton.shop.common.security.RestAuthEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Cấu hình security: stateless JWT, CORS cho frontend, phân quyền theo docs/API.md
 * (🔓 public · 🔐 cần đăng nhập · 👑 cần role ADMIN/STAFF).
 */
@Configuration
@EnableMethodSecurity   // bật @PreAuthorize cho service/controller khi cần siết chi tiết hơn
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RestAuthEntryPoint restAuthEntryPoint;
    private final RestAccessDeniedHandler restAccessDeniedHandler;

    @Value("${app.cors.allowed-origins}")
    private List<String> allowedOrigins;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> {})   // dùng bean corsConfigurationSource bên dưới
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(restAuthEntryPoint)
                        .accessDeniedHandler(restAccessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        // 🔓 public
                        .requestMatchers("/api/v1/ping").permitAll()
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/products/**",
                                "/api/v1/brands", "/api/v1/brands/**",
                                "/api/v1/categories", "/api/v1/categories/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/products/*/reviews").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/media/**").permitAll()   // ảnh sản phẩm đã upload
                        .requestMatchers("/api/v1/payments/vnpay/return", "/api/v1/payments/vnpay/ipn").permitAll()
                        // Chat: khách vãng lai được tạo phiên và nhắn tin (chat_sessions.user_id NULL),
                        // nhưng ĐỌC LẠI lịch sử thì phải đăng nhập và đúng chủ phiên (xem ChatService).
                        // Rule authenticated phải đặt TRƯỚC rule permitAll tổng của /chat/**.
                        .requestMatchers(HttpMethod.GET, "/api/v1/chat/sessions/*/messages").authenticated()
                        .requestMatchers("/api/v1/chat/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()

                        // 👑 Ma trận phân quyền admin (ADR-015): STAFF vận hành, ADMIN toàn quyền.
                        // THỨ TỰ QUAN TRỌNG: rule cụ thể phải đặt TRƯỚC rule /admin/** tổng ở cuối.
                        // STAFF + ADMIN: xử lý đơn, cập nhật tồn kho, kiểm duyệt review, đọc catalog
                        .requestMatchers("/api/v1/admin/orders/**").hasAnyRole("ADMIN", "STAFF")
                        .requestMatchers("/api/v1/admin/inventory/**").hasAnyRole("ADMIN", "STAFF")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/admin/reviews/**").hasAnyRole("ADMIN", "STAFF")
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/admin/products/**",
                                "/api/v1/admin/brands/**",
                                "/api/v1/admin/categories/**").hasAnyRole("ADMIN", "STAFF")
                        // Còn lại dưới /admin/** (ghi catalog, media, users, dashboard) chỉ ADMIN
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        // 🔐 còn lại phải đăng nhập
                        .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(allowedOrigins);
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("*"));
        cfg.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }

    @Bean
    public static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
