package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.auth.DangNhapRequest;
import com.mamnon.dto.auth.NguoiDungDto;
import com.mamnon.dto.auth.PhienDangNhapDto;
import com.mamnon.security.JwtProperties;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    public static final String COOKIE_REFRESH = "refresh_token";
    private static final String COOKIE_PATH = "/api/auth";

    private final AuthService authService;
    private final JwtProperties jwtProperties;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<PhienDangNhapDto>> dangNhap(@Valid @RequestBody DangNhapRequest req) {
        return traPhien(authService.dangNhap(req), "Đăng nhập thành công");
    }

    /** Làm mới access token bằng refresh token trong cookie HttpOnly (xoay vòng token). */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<PhienDangNhapDto>> lamMoi(
            @CookieValue(name = COOKIE_REFRESH, required = false) String refreshToken) {
        return traPhien(authService.lamMoi(refreshToken), null);
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> dangXuat(
            @CookieValue(name = COOKIE_REFRESH, required = false) String refreshToken) {
        authService.dangXuat(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, taoCookie("", Duration.ZERO).toString())
                .body(ApiResponse.ok("Đã đăng xuất", null));
    }

    @GetMapping("/me")
    public ApiResponse<NguoiDungDto> toi(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(authService.thongTin(NguoiDungHienTai.tu(jwt).maTaiKhoan()));
    }

    private ResponseEntity<ApiResponse<PhienDangNhapDto>> traPhien(AuthService.KetQuaXacThuc kq, String message) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, taoCookie(kq.refreshToken(), jwtProperties.refreshTokenTtl()).toString())
                .body(ApiResponse.ok(message, kq.phien()));
    }

    private ResponseCookie taoCookie(String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE_REFRESH, value)
                .httpOnly(true)
                .secure(jwtProperties.cookieSecure())
                .sameSite(jwtProperties.cookieSameSite())
                .path(COOKIE_PATH) // trình duyệt chỉ gửi cookie tới /api/auth/*
                .maxAge(maxAge)
                .build();
    }
}
