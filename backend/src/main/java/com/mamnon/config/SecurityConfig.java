package com.mamnon.config;

import com.mamnon.common.HangSo;
import com.mamnon.security.JsonErrorWriter;
import com.mamnon.security.JwtProperties;
import com.mamnon.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Bảo mật: JWT Bearer (OAuth2 Resource Server), stateless, phân quyền theo vai trò (RBAC).
 * <pre>
 *   /api/public/**                         : ai cũng xem được
 *   /api/auth/login, /refresh, /logout     : không cần access token (refresh dùng cookie HttpOnly)
 *   /api/auth/quen-mat-khau, /dat-lai-mat-khau : không cần token (quên mật khẩu bằng mã OTP email)
 *   /api/admin/**      : ROLE_Admin
 *   /api/giao-vien/**  : ROLE_GiaoVien
 *   /api/phu-huynh/**  : ROLE_PhuHuynh
 *   còn lại            : chỉ cần đăng nhập
 * </pre>
 * Quyền sở hữu dữ liệu (chống IDOR) kiểm tra thêm ở service.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    private static final String[] KHONG_CAN_TOKEN = {
            "/api/public/**", "/api/auth/login", "/api/auth/refresh", "/api/auth/logout",
            "/api/auth/quen-mat-khau", "/api/auth/dat-lai-mat-khau", "/error",
            // WebSocket: bắt tay HTTP không mang được header; xác thực ở frame STOMP CONNECT (XacThucStompInterceptor)
            "/ws", "/ws/**"
    };

    @Value("${app.cors.allowed-origins}")
    private List<String> allowedOrigins;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable) // API stateless dùng Bearer token; cookie refresh có SameSite
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(KHONG_CAN_TOKEN).permitAll()
                        // Ảnh lưu cục bộ khi chưa cấu hình Cloudinary: thẻ <img> không gửi token được.
                        // Tên file là UUID ngẫu nhiên (không đoán được), giống URL công khai của Cloudinary.
                        .requestMatchers(HttpMethod.GET, "/uploads/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole(HangSo.TenVaiTro.ADMIN)
                        .requestMatchers("/api/giao-vien/**").hasRole(HangSo.TenVaiTro.GIAO_VIEN)
                        .requestMatchers("/api/phu-huynh/**").hasRole(HangSo.TenVaiTro.PHU_HUYNH)
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .bearerTokenResolver(bearerTokenResolver())
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(JsonErrorWriter.chuaDangNhap())
                        .accessDeniedHandler(JsonErrorWriter.khongCoQuyen()))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(JsonErrorWriter.chuaDangNhap())
                        .accessDeniedHandler(JsonErrorWriter.khongCoQuyen()));
        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder(JwtService jwtService) {
        return jwtService.accessTokenDecoder();
    }

    /** Claim "vaiTro" (Admin/GiaoVien/PhuHuynh) -> authority ROLE_Admin/ROLE_GiaoVien/ROLE_PhuHuynh. */
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName(JwtService.CLAIM_VAI_TRO);
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }

    /**
     * Bỏ qua header Authorization ở các đường dẫn công khai: access token đã hết hạn
     * không được làm hỏng việc xem trang chủ hay gọi /api/auth/refresh.
     */
    private BearerTokenResolver bearerTokenResolver() {
        DefaultBearerTokenResolver macDinh = new DefaultBearerTokenResolver();
        return request -> {
            String uri = request.getRequestURI();
            if (uri.startsWith("/api/public/") || uri.startsWith("/uploads/") || uri.equals("/api/auth/login")
                    || uri.equals("/api/auth/refresh") || uri.equals("/api/auth/logout") || uri.startsWith("/ws")) {
                return null;
            }
            return macDinh.resolve(request);
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true); // cần để trình duyệt gửi cookie refresh token
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
