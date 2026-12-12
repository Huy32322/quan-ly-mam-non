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
    /**
     * Đánh dấu phiên "không ghi nhớ": cookie phiên (không Max-Age, mất khi đóng trình duyệt) đi kèm refresh_token.
     * Có cookie này thì mỗi lần làm mới / đổi mật khẩu, refresh_token mới cũng là cookie phiên.
     */
    public static final String COOKIE_PHIEN_TAM = "phien_tam";
    private static final String COOKIE_PATH = "/api/auth";
    private static final Duration COOKIE_PHIEN = Duration.ofSeconds(-1); // không ghi Max-Age

    private final AuthService authService;
    private final JwtProperties jwtProperties;
    private final QuenMatKhauService quenMatKhauService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<PhienDangNhapDto>> dangNhap(@Valid @RequestBody DangNhapRequest req) {
        AuthService.KetQuaXacThuc kq = authService.dangNhap(req);
        ResponseCookie danhDau = req.coGhiNho()
                ? taoCookie(COOKIE_PHIEN_TAM, "", Duration.ZERO)     // ghi nhớ: xóa dấu của lần trước nếu có
                : taoCookie(COOKIE_PHIEN_TAM, "1", COOKIE_PHIEN);
        return traPhien(kq, !req.coGhiNho(), "Đăng nhập thành công", danhDau);
    }

    /** Làm mới access token bằng refresh token trong cookie HttpOnly (xoay vòng token). */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<PhienDangNhapDto>> lamMoi(
            @CookieValue(name = COOKIE_REFRESH, required = false) String refreshToken,
            @CookieValue(name = COOKIE_PHIEN_TAM, required = false) String phienTam) {
        return traPhien(authService.lamMoi(refreshToken), phienTam != null, null);
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> dangXuat(
            @CookieValue(name = COOKIE_REFRESH, required = false) String refreshToken) {
        authService.dangXuat(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        taoCookie(COOKIE_REFRESH, "", Duration.ZERO).toString(),
                        taoCookie(COOKIE_PHIEN_TAM, "", Duration.ZERO).toString())
                .body(ApiResponse.ok("Đã đăng xuất", null));
    }

    @GetMapping("/me")
    public ApiResponse<NguoiDungDto> toi(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(authService.thongTin(NguoiDungHienTai.tu(jwt).maTaiKhoan()));
    }

    /** Đổi mật khẩu (cần đăng nhập): trả phiên mới + cookie refresh mới để thiết bị này vẫn đăng nhập. */
    @PostMapping("/doi-mat-khau")
    public ResponseEntity<ApiResponse<PhienDangNhapDto>> doiMatKhau(@AuthenticationPrincipal Jwt jwt,
                                                                    @Valid @RequestBody DoiMatKhauRequest req,
                                                                    @CookieValue(name = COOKIE_PHIEN_TAM, required = false) String phienTam) {
        return traPhien(authService.doiMatKhau(NguoiDungHienTai.tu(jwt).maTaiKhoan(), req), phienTam != null,
                "Đã đổi mật khẩu");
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

    /** phienTam: true => cookie refresh không có Max-Age (trình duyệt xóa khi đóng). */
    private ResponseEntity<ApiResponse<PhienDangNhapDto>> traPhien(AuthService.KetQuaXacThuc kq, boolean phienTam,
                                                                   String message, ResponseCookie... them) {
        Duration song = phienTam ? COOKIE_PHIEN : jwtProperties.refreshTokenTtl();
        String[] cookies = new String[them.length + 1];
        cookies[0] = taoCookie(COOKIE_REFRESH, kq.refreshToken(), song).toString();
        for (int i = 0; i < them.length; i++) {
            cookies[i + 1] = them[i].toString();
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies)
                .body(ApiResponse.ok(message, kq.phien()));
    }

    private ResponseCookie taoCookie(String ten, String value, Duration maxAge) {
        return ResponseCookie.from(ten, value)
                .httpOnly(true)
                .secure(jwtProperties.cookieSecure())
                .sameSite(jwtProperties.cookieSameSite())
                .path(COOKIE_PATH) // trình duyệt chỉ gửi cookie tới /api/auth/*
                .maxAge(maxAge)
                .build();
    }
}
