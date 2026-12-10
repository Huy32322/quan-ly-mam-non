package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.hocphi.*;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.HocPhiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Học phí: danh mục khoản thu, chốt sổ hóa đơn tháng theo lớp (Admin) và học phí của con (Phụ huynh). */
@RestController
@RequiredArgsConstructor
public class HocPhiController {

    private final HocPhiService hocPhiService;

    @GetMapping("/api/admin/hoc-phi/khoan-thu")
    public ApiResponse<List<KhoanThuDto>> dsKhoanThu() {
        return ApiResponse.ok(hocPhiService.dsKhoanThu());
    }

    @PostMapping("/api/admin/hoc-phi/khoan-thu")
    public ApiResponse<KhoanThuDto> themKhoanThu(@Valid @RequestBody LuuKhoanThuRequest req) {
        return ApiResponse.ok("Đã thêm khoản thu", hocPhiService.themKhoanThu(req));
    }

    @PutMapping("/api/admin/hoc-phi/khoan-thu/{maKhoanThu}")
    public ApiResponse<KhoanThuDto> suaKhoanThu(@PathVariable Integer maKhoanThu,
                                                @Valid @RequestBody LuuKhoanThuRequest req) {
        return ApiResponse.ok("Đã lưu khoản thu", hocPhiService.suaKhoanThu(maKhoanThu, req));
    }

    @DeleteMapping("/api/admin/hoc-phi/khoan-thu/{maKhoanThu}")
    public ApiResponse<Void> xoaKhoanThu(@PathVariable Integer maKhoanThu) {
        hocPhiService.xoaKhoanThu(maKhoanThu);
        return ApiResponse.ok("Đã xóa khoản thu", null);
    }

    @GetMapping("/api/admin/hoc-phi/hoa-don")
    public ApiResponse<BangHoaDonThangDto> bangThang(@RequestParam int thang, @RequestParam int nam,
                                                     @RequestParam(required = false) Integer maLop) {
        return ApiResponse.ok(hocPhiService.bangThang(thang, nam, maLop));
    }

    @PostMapping("/api/admin/hoc-phi/chot-so")
    public ApiResponse<KetQuaChotSoDto> chotSo(@Valid @RequestBody ChotSoRequest req) {
        KetQuaChotSoDto kq = hocPhiService.chotSo(req);
        return ApiResponse.ok(kq.thongDiep(), kq);
    }

    @GetMapping("/api/phu-huynh/con/{maTre}/hoc-phi")
    public ApiResponse<HocPhiCuaConDto> cuaCon(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre) {
        return ApiResponse.ok(hocPhiService.cuaCon(NguoiDungHienTai.tu(jwt), maTre));
    }
}
