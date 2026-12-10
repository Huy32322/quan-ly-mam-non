package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.common.HangSo;
import com.mamnon.dto.dontu.DonNghiDto;
import com.mamnon.dto.dontu.DonThuocDto;
import com.mamnon.dto.dontu.TaoDonNghiRequest;
import com.mamnon.dto.dontu.XuLyDonNghiRequest;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.DonTuService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Đơn xin nghỉ + đơn dặn thuốc. Phụ huynh: /api/phu-huynh/con/{maTre}/don-nghi|don-thuoc;
 * giáo viên: /api/giao-vien/lop/{maLop}/don-nghi|don-thuoc. Quyền sở hữu kiểm tra trong DonTuService.
 */
@RestController
@RequiredArgsConstructor
public class DonTuController {

    private final DonTuService donTuService;

    // ------------------------------------------------------------ Phụ huynh: đơn xin nghỉ

    @GetMapping("/api/phu-huynh/con/{maTre}/don-nghi")
    public ApiResponse<List<DonNghiDto>> donNghiCuaCon(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre) {
        return ApiResponse.ok(donTuService.donNghiCuaCon(NguoiDungHienTai.tu(jwt), maTre));
    }

    @PostMapping("/api/phu-huynh/con/{maTre}/don-nghi")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DonNghiDto> taoDonNghi(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre,
                                              @Valid @RequestBody TaoDonNghiRequest req) {
        return ApiResponse.ok("Đã gửi đơn xin nghỉ", donTuService.taoDonNghi(NguoiDungHienTai.tu(jwt), maTre, req));
    }

    @DeleteMapping("/api/phu-huynh/con/{maTre}/don-nghi/{maDonNghi}")
    public ApiResponse<Void> huyDonNghi(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre,
                                        @PathVariable Integer maDonNghi) {
        donTuService.huyDonNghi(NguoiDungHienTai.tu(jwt), maTre, maDonNghi);
        return ApiResponse.ok("Đã hủy đơn xin nghỉ", null);
    }

    // ------------------------------------------------------------ Phụ huynh: đơn dặn thuốc

    @GetMapping("/api/phu-huynh/con/{maTre}/don-thuoc")
    public ApiResponse<List<DonThuocDto>> donThuocCuaCon(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre) {
        return ApiResponse.ok(donTuService.donThuocCuaCon(NguoiDungHienTai.tu(jwt), maTre));
    }

    /** multipart: ngayApDung, chiTietThuoc, anh (ảnh đơn thuốc, tùy chọn). */
    @PostMapping(path = "/api/phu-huynh/con/{maTre}/don-thuoc", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DonThuocDto> taoDonThuoc(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre,
                                                @RequestParam(required = false) LocalDate ngayApDung,
                                                @RequestParam(required = false) String chiTietThuoc,
                                                @RequestPart(value = "anh", required = false) MultipartFile anh) {
        return ApiResponse.ok("Đã gửi đơn dặn thuốc",
                donTuService.taoDonThuoc(NguoiDungHienTai.tu(jwt), maTre, ngayApDung, chiTietThuoc, anh));
    }

    @DeleteMapping("/api/phu-huynh/con/{maTre}/don-thuoc/{maDonThuoc}")
    public ApiResponse<Void> huyDonThuoc(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre,
                                         @PathVariable Integer maDonThuoc) {
        donTuService.huyDonThuoc(NguoiDungHienTai.tu(jwt), maTre, maDonThuoc);
        return ApiResponse.ok("Đã hủy đơn dặn thuốc", null);
    }

    // ------------------------------------------------------------ Giáo viên

    @GetMapping("/api/giao-vien/lop/{maLop}/don-nghi")
    public ApiResponse<List<DonNghiDto>> donNghiCuaLop(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                                       @RequestParam(required = false) String trangThai) {
        return ApiResponse.ok(donTuService.donNghiCuaLop(NguoiDungHienTai.tu(jwt), maLop, trangThai));
    }

    @GetMapping("/api/giao-vien/lop/{maLop}/don-nghi/cho-duyet")
    public ApiResponse<Map<String, Long>> demDonCho(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop) {
        return ApiResponse.ok(Map.of("soLuong", donTuService.demDonNghiCho(NguoiDungHienTai.tu(jwt), maLop)));
    }

    @PatchMapping("/api/giao-vien/lop/{maLop}/don-nghi/{maDonNghi}")
    public ApiResponse<DonNghiDto> xuLyDonNghi(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                               @PathVariable Integer maDonNghi, @Valid @RequestBody XuLyDonNghiRequest req) {
        DonNghiDto kq = donTuService.xuLyDonNghi(NguoiDungHienTai.tu(jwt), maLop, maDonNghi, req);
        return ApiResponse.ok("Đã " + (HangSo.TrangThaiDonNghi.TU_CHOI.equals(kq.trangThaiDuyet()) ? "từ chối" : "xác nhận") + " đơn nghỉ", kq);
    }

    @GetMapping("/api/giao-vien/lop/{maLop}/don-thuoc")
    public ApiResponse<List<DonThuocDto>> donThuocCuaLop(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                                         @RequestParam(required = false) LocalDate ngay) {
        return ApiResponse.ok(donTuService.donThuocCuaLop(NguoiDungHienTai.tu(jwt), maLop, ngay));
    }

    @PatchMapping("/api/giao-vien/lop/{maLop}/don-thuoc/{maDonThuoc}/da-cho-uong")
    public ApiResponse<DonThuocDto> choUong(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                            @PathVariable Integer maDonThuoc) {
        return ApiResponse.ok("Đã xác nhận cho uống thuốc",
                donTuService.choUong(NguoiDungHienTai.tu(jwt), maLop, maDonThuoc));
    }
}
