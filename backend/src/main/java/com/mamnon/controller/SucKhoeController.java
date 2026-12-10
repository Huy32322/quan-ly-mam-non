package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.suckhoe.LuuSucKhoeRequest;
import com.mamnon.dto.suckhoe.SucKhoeLopDto;
import com.mamnon.dto.suckhoe.TangTruongDto;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.SucKhoeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/** Sức khỏe định kỳ: giáo viên nhập số đo theo lớp, phụ huynh xem tăng trưởng của con. */
@RestController
@RequiredArgsConstructor
public class SucKhoeController {

    private final SucKhoeService sucKhoeService;

    @GetMapping("/api/giao-vien/lop/{maLop}/suc-khoe")
    public ApiResponse<SucKhoeLopDto> bangNgay(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                               @RequestParam(required = false)
                                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay) {
        return ApiResponse.ok(sucKhoeService.bangNgay(NguoiDungHienTai.tu(jwt), maLop, ngay));
    }

    @PutMapping("/api/giao-vien/lop/{maLop}/suc-khoe")
    public ApiResponse<SucKhoeLopDto> luu(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                          @Valid @RequestBody LuuSucKhoeRequest req) {
        return ApiResponse.ok("Đã lưu số đo " + req.ds().size() + " trẻ",
                sucKhoeService.luu(NguoiDungHienTai.tu(jwt), maLop, req));
    }

    @DeleteMapping("/api/giao-vien/lop/{maLop}/suc-khoe/{maTre}")
    public ApiResponse<SucKhoeLopDto> xoa(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                          @PathVariable Integer maTre, @RequestParam(required = false)
                                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay) {
        return ApiResponse.ok("Đã xóa số đo", sucKhoeService.xoa(NguoiDungHienTai.tu(jwt), maLop, maTre, ngay));
    }

    @GetMapping("/api/phu-huynh/con/{maTre}/suc-khoe")
    public ApiResponse<TangTruongDto> tangTruong(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre) {
        return ApiResponse.ok(sucKhoeService.tangTruong(NguoiDungHienTai.tu(jwt), maTre));
    }
}
