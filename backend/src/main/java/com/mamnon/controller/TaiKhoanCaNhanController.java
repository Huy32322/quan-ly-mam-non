package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.taikhoan.CapNhatHoSoRequest;
import com.mamnon.dto.taikhoan.HoSoCaNhanDto;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.HoSoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Hồ sơ cá nhân cho mọi vai trò đã đăng nhập (đổi mật khẩu ở /api/auth/doi-mat-khau vì cần đặt cookie). */
@RestController
@RequestMapping("/api/tai-khoan/toi")
@RequiredArgsConstructor
public class TaiKhoanCaNhanController {

    private final HoSoService hoSoService;

    @GetMapping
    public ApiResponse<HoSoCaNhanDto> xem(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(hoSoService.xem(NguoiDungHienTai.tu(jwt).maTaiKhoan()));
    }

    @PutMapping
    public ApiResponse<HoSoCaNhanDto> capNhat(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CapNhatHoSoRequest req) {
        return ApiResponse.ok("Đã lưu hồ sơ", hoSoService.capNhat(NguoiDungHienTai.tu(jwt).maTaiKhoan(), req));
    }

    @PostMapping(value = "/anh-dai-dien", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<HoSoCaNhanDto> doiAnh(@AuthenticationPrincipal Jwt jwt,
                                            @RequestParam(value = "anh", required = false) MultipartFile anh) {
        return ApiResponse.ok("Đã đổi ảnh đại diện", hoSoService.doiAnhDaiDien(NguoiDungHienTai.tu(jwt).maTaiKhoan(), anh));
    }
}
