package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.TrangDto;
import com.mamnon.dto.thongbao.ThongBaoDto;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.ThongBaoService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Hộp thư thông báo của người đang đăng nhập (mọi vai trò). Chỉ thao tác trên thông báo của chính mình:
 * mã tài khoản lấy từ token, không nhận từ client.
 */
@Validated
@RestController
@RequestMapping("/api/thong-bao")
@RequiredArgsConstructor
public class ThongBaoController {

    private final ThongBaoService thongBaoService;

    @GetMapping("/cua-toi")
    public ApiResponse<TrangDto<ThongBaoDto>> cuaToi(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Trang không hợp lệ") int trang,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Kích thước trang tối thiểu là 1")
            @Max(value = 100, message = "Kích thước trang tối đa là 100") int kichThuoc) {
        return ApiResponse.ok(thongBaoService.hopThu(NguoiDungHienTai.tu(jwt).maTaiKhoan(), trang, kichThuoc));
    }

    @GetMapping("/chua-doc")
    public ApiResponse<Map<String, Long>> chuaDoc(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(Map.of("soLuong", thongBaoService.demChuaDoc(NguoiDungHienTai.tu(jwt).maTaiKhoan())));
    }

    @PatchMapping("/{maThongBao}/da-doc")
    public ApiResponse<Void> daDoc(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maThongBao) {
        thongBaoService.danhDauDaDoc(maThongBao, NguoiDungHienTai.tu(jwt).maTaiKhoan());
        return ApiResponse.ok("Đã đánh dấu đã đọc", null);
    }

    @PatchMapping("/da-doc-tat-ca")
    public ApiResponse<Map<String, Integer>> daDocTatCa(@AuthenticationPrincipal Jwt jwt) {
        int soLuong = thongBaoService.danhDauTatCaDaDoc(NguoiDungHienTai.tu(jwt).maTaiKhoan());
        return ApiResponse.ok("Đã đánh dấu tất cả là đã đọc", Map.of("soLuong", soLuong));
    }
}
