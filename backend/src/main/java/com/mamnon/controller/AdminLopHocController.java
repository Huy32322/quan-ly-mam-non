package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.admin.KhoiLopRequest;
import com.mamnon.dto.admin.LopHocDto;
import com.mamnon.dto.admin.LopHocRequest;
import com.mamnon.dto.admin.NamHocDto;
import com.mamnon.dto.admin.NamHocRequest;
import com.mamnon.dto.admin.PhanCongDto;
import com.mamnon.dto.admin.PhanCongRequest;
import com.mamnon.dto.publicsite.KhoiLopDto;
import com.mamnon.service.LopHocService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Admin: năm học, khối lớp, lớp học, phân công giảng dạy. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminLopHocController {

    private final LopHocService lopHocService;

    // ------------------------------------------------------------ Năm học

    @GetMapping("/nam-hoc")
    public ApiResponse<List<NamHocDto>> danhSachNamHoc() {
        return ApiResponse.ok(lopHocService.danhSachNamHoc());
    }

    @PostMapping("/nam-hoc")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<NamHocDto> taoNamHoc(@Valid @RequestBody NamHocRequest req) {
        return ApiResponse.ok("Đã tạo năm học", lopHocService.taoNamHoc(req));
    }

    @PutMapping("/nam-hoc/{maNamHoc}")
    public ApiResponse<NamHocDto> suaNamHoc(@PathVariable Integer maNamHoc, @Valid @RequestBody NamHocRequest req) {
        return ApiResponse.ok("Đã cập nhật năm học", lopHocService.suaNamHoc(maNamHoc, req));
    }

    @PutMapping("/nam-hoc/{maNamHoc}/hien-hanh")
    public ApiResponse<NamHocDto> datHienHanh(@PathVariable Integer maNamHoc) {
        return ApiResponse.ok("Đã đặt làm năm học hiện hành", lopHocService.datHienHanh(maNamHoc));
    }

    @DeleteMapping("/nam-hoc/{maNamHoc}")
    public ApiResponse<Void> xoaNamHoc(@PathVariable Integer maNamHoc) {
        lopHocService.xoaNamHoc(maNamHoc);
        return ApiResponse.ok("Đã xóa năm học", null);
    }

    // ------------------------------------------------------------ Khối lớp

    @GetMapping("/khoi-lop")
    public ApiResponse<List<KhoiLopDto>> danhSachKhoi() {
        return ApiResponse.ok(lopHocService.danhSachKhoi());
    }

    @PostMapping("/khoi-lop")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<KhoiLopDto> taoKhoi(@Valid @RequestBody KhoiLopRequest req) {
        return ApiResponse.ok("Đã tạo khối lớp", lopHocService.taoKhoi(req));
    }

    @PutMapping("/khoi-lop/{maKhoi}")
    public ApiResponse<KhoiLopDto> suaKhoi(@PathVariable Integer maKhoi, @Valid @RequestBody KhoiLopRequest req) {
        return ApiResponse.ok("Đã cập nhật khối lớp", lopHocService.suaKhoi(maKhoi, req));
    }

    @DeleteMapping("/khoi-lop/{maKhoi}")
    public ApiResponse<Void> xoaKhoi(@PathVariable Integer maKhoi) {
        lopHocService.xoaKhoi(maKhoi);
        return ApiResponse.ok("Đã xóa khối lớp", null);
    }

    // ------------------------------------------------------------ Lớp học

    /** maNamHoc bỏ trống => năm học hiện hành. */
    @GetMapping("/lop-hoc")
    public ApiResponse<List<LopHocDto>> danhSachLop(@RequestParam(required = false) Integer maNamHoc) {
        return ApiResponse.ok(lopHocService.danhSachLop(maNamHoc));
    }

    @PostMapping("/lop-hoc")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<LopHocDto> taoLop(@Valid @RequestBody LopHocRequest req) {
        return ApiResponse.ok("Đã tạo lớp học", lopHocService.taoLop(req));
    }

    @PutMapping("/lop-hoc/{maLop}")
    public ApiResponse<LopHocDto> suaLop(@PathVariable Integer maLop, @Valid @RequestBody LopHocRequest req) {
        return ApiResponse.ok("Đã cập nhật lớp học", lopHocService.suaLop(maLop, req));
    }

    @DeleteMapping("/lop-hoc/{maLop}")
    public ApiResponse<Void> xoaLop(@PathVariable Integer maLop) {
        lopHocService.xoaLop(maLop);
        return ApiResponse.ok("Đã xóa lớp học", null);
    }

    // ------------------------------------------------------------ Phân công

    @GetMapping("/lop-hoc/{maLop}/phan-cong")
    public ApiResponse<List<PhanCongDto>> phanCongCuaLop(@PathVariable Integer maLop) {
        return ApiResponse.ok(lopHocService.phanCongCuaLop(maLop));
    }

    @PostMapping("/lop-hoc/{maLop}/phan-cong")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PhanCongDto> phanCong(@PathVariable Integer maLop, @Valid @RequestBody PhanCongRequest req) {
        return ApiResponse.ok("Đã phân công giáo viên", lopHocService.phanCong(maLop, req));
    }

    @DeleteMapping("/phan-cong/{maPhanCong}")
    public ApiResponse<Void> huyPhanCong(@PathVariable Integer maPhanCong) {
        lopHocService.huyPhanCong(maPhanCong);
        return ApiResponse.ok("Đã hủy phân công", null);
    }
}
