package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.TrangDto;
import com.mamnon.dto.admin.GiaoVienDto;
import com.mamnon.dto.admin.GiaoVienRequest;
import com.mamnon.dto.admin.KetQuaTaoTaiKhoan;
import com.mamnon.dto.admin.PhuHuynhDto;
import com.mamnon.dto.admin.PhuHuynhRequest;
import com.mamnon.dto.admin.TrangThaiRequest;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.NhanSuService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/** Admin: tài khoản & hồ sơ giáo viên / phụ huynh (URL /api/admin/** chỉ cho vai trò Admin, xem SecurityConfig). */
@Validated
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminNhanSuController {

    private final NhanSuService nhanSuService;

    // ------------------------------------------------------------ Giáo viên

    @GetMapping("/giao-vien")
    public ApiResponse<TrangDto<GiaoVienDto>> danhSachGiaoVien(
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(required = false) Boolean hoatDong,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Trang không hợp lệ") int trang,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Kích thước trang tối thiểu là 1")
            @Max(value = 100, message = "Kích thước trang tối đa là 100") int kichThuoc) {
        return ApiResponse.ok(nhanSuService.danhSachGiaoVien(tuKhoa, hoatDong,
                PageRequest.of(trang, kichThuoc, Sort.by("hoTen", "maGiaoVien"))));
    }

    @PostMapping("/giao-vien")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<KetQuaTaoTaiKhoan<GiaoVienDto>> taoGiaoVien(@Valid @RequestBody GiaoVienRequest req) {
        return ApiResponse.ok("Đã tạo tài khoản giáo viên", nhanSuService.taoGiaoVien(req));
    }

    @PutMapping("/giao-vien/{maGiaoVien}")
    public ApiResponse<GiaoVienDto> suaGiaoVien(@PathVariable Integer maGiaoVien, @Valid @RequestBody GiaoVienRequest req) {
        return ApiResponse.ok("Đã cập nhật giáo viên", nhanSuService.suaGiaoVien(maGiaoVien, req));
    }

    // ------------------------------------------------------------ Phụ huynh

    @GetMapping("/phu-huynh")
    public ApiResponse<TrangDto<PhuHuynhDto>> danhSachPhuHuynh(
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(required = false) Boolean hoatDong,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Trang không hợp lệ") int trang,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Kích thước trang tối thiểu là 1")
            @Max(value = 100, message = "Kích thước trang tối đa là 100") int kichThuoc) {
        return ApiResponse.ok(nhanSuService.danhSachPhuHuynh(tuKhoa, hoatDong,
                PageRequest.of(trang, kichThuoc, Sort.by("hoTen", "maPhuHuynh"))));
    }

    @PostMapping("/phu-huynh")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<KetQuaTaoTaiKhoan<PhuHuynhDto>> taoPhuHuynh(@Valid @RequestBody PhuHuynhRequest req) {
        return ApiResponse.ok("Đã tạo tài khoản phụ huynh", nhanSuService.taoPhuHuynh(req));
    }

    @PutMapping("/phu-huynh/{maPhuHuynh}")
    public ApiResponse<PhuHuynhDto> suaPhuHuynh(@PathVariable Integer maPhuHuynh, @Valid @RequestBody PhuHuynhRequest req) {
        return ApiResponse.ok("Đã cập nhật phụ huynh", nhanSuService.suaPhuHuynh(maPhuHuynh, req));
    }

    // ------------------------------------------------------------ Tài khoản (dùng chung)

    @PatchMapping("/tai-khoan/{maTaiKhoan}/trang-thai")
    public ApiResponse<Void> doiTrangThai(@PathVariable Integer maTaiKhoan, @Valid @RequestBody TrangThaiRequest req,
                                          @AuthenticationPrincipal Jwt jwt) {
        nhanSuService.doiTrangThai(maTaiKhoan, req.hoatDong(), NguoiDungHienTai.tu(jwt).maTaiKhoan());
        return ApiResponse.ok(req.hoatDong() ? "Đã mở khóa tài khoản" : "Đã khóa tài khoản", null);
    }

    @PostMapping("/tai-khoan/{maTaiKhoan}/dat-lai-mat-khau")
    public ApiResponse<KetQuaTaoTaiKhoan<Void>> datLaiMatKhau(@PathVariable Integer maTaiKhoan,
                                                             @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok("Đã đặt lại mật khẩu",
                nhanSuService.datLaiMatKhau(maTaiKhoan, NguoiDungHienTai.tu(jwt).maTaiKhoan()));
    }
}
