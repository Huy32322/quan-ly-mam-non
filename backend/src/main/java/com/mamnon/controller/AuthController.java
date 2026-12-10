package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.auth.DangNhapRequest;
import com.mamnon.dto.auth.DatLaiMatKhauRequest;
import com.mamnon.dto.auth.DoiMatKhauRequest;
import com.mamnon.dto.auth.QuenMatKhauRequest;
import com.mamnon.dto.auth.NguoiDungDto;
import com.mamnon.dto.auth.PhienDangNhapDto;
import com.mamnon.security.JwtProperties;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.AuthService;
import com.mamnon.service.QuenMatKhauService;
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
    private final QuenMatKhauService quenMatKhauService;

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

    /** Đổi mật khẩu (cần đăng nhập): trả phiên mới + cookie refresh mới để thiết bị này vẫn đăng nhập. */
    @PostMapping("/doi-mat-khau")
    public ResponseEntity<ApiResponse<PhienDangNhapDto>> doiMatKhau(@AuthenticationPrincipal Jwt jwt,
                                                                    @Valid @RequestBody DoiMatKhauRequest req) {
        return traPhien(authService.doiMatKhau(NguoiDungHienTai.tu(jwt).maTaiKhoan(), req), "Đã đổi mật khẩu");
    }

    /** Quên mật khẩu bước 1: luôn trả cùng 1 câu, không cho biết tài khoản có tồn tại hay không. */
    @PostMapping("/quen-mat-khau")
    public ApiResponse<Void> quenMatKhau(@Valid @RequestBody QuenMatKhauRequest req) {
        quenMatKhauService.guiMa(req.dinhDanh());
        return ApiResponse.ok("Nếu thông tin đúng và tài khoản đã đăng ký email, mã xác nhận 6 số đã được gửi tới email đó. "
                + "Mã có hiệu lực 10 phút.", null);
    }

    /** Quên mật khẩu bước 2: mã OTP + mật khẩu mới. Thành công thì mọi phiên đăng nhập cũ bị thu hồi. */
    @PostMapping("/dat-lai-mat-khau")
    public ApiResponse<Void> datLaiMatKhau(@Valid @RequestBody DatLaiMatKhauRequest req) {
        quenMatKhauService.datLai(req);
        return ApiResponse.ok("Đã đặt lại mật khẩu, vui lòng đăng nhập bằng mật khẩu mới", null);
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
