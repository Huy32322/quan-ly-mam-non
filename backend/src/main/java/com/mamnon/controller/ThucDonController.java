package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.thucdon.LuuThucDonRequest;
import com.mamnon.dto.thucdon.SaoChepThucDonRequest;
import com.mamnon.dto.thucdon.ThucDonCuaConDto;
import com.mamnon.dto.thucdon.ThucDonDto;
import com.mamnon.dto.thucdon.ThucDonTuanDto;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.ThucDonService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

/** Thực đơn: admin soạn theo tuần (/api/admin/thuc-don), phụ huynh xem theo khối của con. tuan = ngày bất kỳ trong tuần. */
@RestController
@RequiredArgsConstructor
public class ThucDonController {

    private final ThucDonService thucDonService;

    @GetMapping("/api/admin/thuc-don")
    public ApiResponse<ThucDonTuanDto> tuan(@RequestParam(required = false)
                                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuan) {
        return ApiResponse.ok(thucDonService.tuan(tuan));
    }

    @PutMapping("/api/admin/thuc-don")
    public ApiResponse<ThucDonDto> luu(@Valid @RequestBody LuuThucDonRequest req) {
        return ApiResponse.ok("Đã lưu thực đơn", thucDonService.luu(req));
    }

    @DeleteMapping("/api/admin/thuc-don/{maThucDon}")
    public ApiResponse<Void> xoa(@PathVariable Integer maThucDon) {
        thucDonService.xoa(maThucDon);
        return ApiResponse.ok("Đã xóa thực đơn", null);
    }

    @PostMapping("/api/admin/thuc-don/sao-chep")
    public ApiResponse<Map<String, Integer>> saoChep(@Valid @RequestBody SaoChepThucDonRequest req) {
        int so = thucDonService.saoChep(req.tuTuan(), req.denTuan());
        return ApiResponse.ok(so == 0 ? "Tuần đích đã có đủ thực đơn, không có gì để sao chép"
                : "Đã sao chép " + so + " thực đơn", Map.of("soThucDon", so));
    }

    @GetMapping("/api/phu-huynh/con/{maTre}/thuc-don")
    public ApiResponse<ThucDonCuaConDto> cuaCon(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre,
                                                @RequestParam(required = false)
                                                @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuan) {
        return ApiResponse.ok(thucDonService.cuaCon(NguoiDungHienTai.tu(jwt), maTre, tuan));
    }
}
