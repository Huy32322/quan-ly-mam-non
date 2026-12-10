package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.phuhuynh.ConCuaToiDto;
import com.mamnon.dto.phuhuynh.DiemDanhCuaConDto;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.PhuHuynhService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

/** Phụ huynh: chỉ xem được con mình (OwnershipService). */
@RestController
@RequestMapping("/api/phu-huynh")
@RequiredArgsConstructor
public class PhuHuynhController {

    private final PhuHuynhService phuHuynhService;

    @GetMapping("/con")
    public ApiResponse<List<ConCuaToiDto>> conCuaToi(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(phuHuynhService.conCuaToi(NguoiDungHienTai.tu(jwt)));
    }

    @GetMapping("/con/{maTre}/diem-danh")
    public ApiResponse<List<DiemDanhCuaConDto>> diemDanh(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre,
                                                         @RequestParam(required = false)
                                                         @DateTimeFormat(pattern = "yyyy-MM") YearMonth thang) {
        return ApiResponse.ok(phuHuynhService.diemDanhThang(NguoiDungHienTai.tu(jwt), maTre, thang));
    }
}
