package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.giaovien.BangDiemDanhThangDto;
import com.mamnon.dto.giaovien.DiemDanhNgayDto;
import com.mamnon.dto.giaovien.DongDiemDanhDto;
import com.mamnon.dto.giaovien.LopCuaToiDto;
import com.mamnon.dto.giaovien.LuuDiemDanhRequest;
import com.mamnon.dto.giaovien.TraTreRequest;
import com.mamnon.dto.giaovien.TreTrongLopDto;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.DiemDanhService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** Giáo viên: lớp được phân công, danh sách trẻ, điểm danh. Quyền theo lớp kiểm tra trong DiemDanhService. */
@RestController
@RequestMapping("/api/giao-vien")
@RequiredArgsConstructor
public class GiaoVienController {

    private final DiemDanhService diemDanhService;

    @GetMapping("/lop")
    public ApiResponse<List<LopCuaToiDto>> lopCuaToi(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(diemDanhService.lopCuaToi(NguoiDungHienTai.tu(jwt)));
    }

    @GetMapping("/lop/{maLop}/tre")
    public ApiResponse<List<TreTrongLopDto>> dsTre(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop) {
        return ApiResponse.ok(diemDanhService.dsTre(NguoiDungHienTai.tu(jwt), maLop));
    }

    /** ngay bỏ trống = hôm nay. */
    @GetMapping("/lop/{maLop}/diem-danh")
    public ApiResponse<DiemDanhNgayDto> bangNgay(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                                 @RequestParam(required = false)
                                                 @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay) {
        return ApiResponse.ok(diemDanhService.bangNgay(NguoiDungHienTai.tu(jwt), maLop, ngay));
    }

    @PutMapping("/lop/{maLop}/diem-danh")
    public ApiResponse<DiemDanhNgayDto> luu(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                            @Valid @RequestBody LuuDiemDanhRequest req) {
        return ApiResponse.ok("Đã lưu điểm danh", diemDanhService.luu(NguoiDungHienTai.tu(jwt), maLop, req));
    }

    @PutMapping("/lop/{maLop}/diem-danh/{maTre}/tra-tre")
    public ApiResponse<DongDiemDanhDto> traTre(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                               @PathVariable Integer maTre, @Valid @RequestBody TraTreRequest req) {
        return ApiResponse.ok("Đã trả trẻ", diemDanhService.traTre(NguoiDungHienTai.tu(jwt), maLop, maTre, req));
    }

    /** thang dạng 2026-12, bỏ trống = tháng này. */
    @GetMapping("/lop/{maLop}/diem-danh/thang")
    public ApiResponse<BangDiemDanhThangDto> bangThang(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                                       @RequestParam(required = false)
                                                       @DateTimeFormat(pattern = "yyyy-MM") YearMonth thang) {
        return ApiResponse.ok(diemDanhService.bangThang(NguoiDungHienTai.tu(jwt), maLop, thang));
    }
}
