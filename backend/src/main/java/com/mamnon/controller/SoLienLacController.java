package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.solienlac.AnhAlbumDto;
import com.mamnon.dto.solienlac.LuuSoLienLacRequest;
import com.mamnon.dto.solienlac.PhanHoiRequest;
import com.mamnon.dto.solienlac.SoLienLacDto;
import com.mamnon.dto.solienlac.SoLienLacLopDto;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.SoLienLacService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Sổ liên lạc 2 chiều + album ảnh. Giáo viên: /api/giao-vien/lop/{maLop}/so-lien-lac/**;
 * phụ huynh: /api/phu-huynh/con/{maTre}/so-lien-lac/**, /album. Quyền theo URL ở SecurityConfig,
 * quyền sở hữu lớp / trẻ kiểm tra trong SoLienLacService (OwnershipService).
 */
@RestController
@RequiredArgsConstructor
public class SoLienLacController {

    private final SoLienLacService soLienLacService;

    // ------------------------------------------------------------ Giáo viên

    @GetMapping("/api/giao-vien/lop/{maLop}/so-lien-lac")
    public ApiResponse<SoLienLacLopDto> bangNgay(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                                 @RequestParam(required = false) LocalDate ngay) {
        return ApiResponse.ok(soLienLacService.bangNgay(NguoiDungHienTai.tu(jwt), maLop, ngay));
    }

    @PutMapping("/api/giao-vien/lop/{maLop}/so-lien-lac")
    public ApiResponse<SoLienLacLopDto> luu(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                            @Valid @RequestBody LuuSoLienLacRequest req) {
        return ApiResponse.ok("Đã lưu sổ liên lạc", soLienLacService.luu(NguoiDungHienTai.tu(jwt), maLop, req));
    }

    /** multipart: files (1-10 ảnh), ngay, dsMaTre (lặp lại tham số hoặc "1,2,3"). */
    @PostMapping(path = "/api/giao-vien/lop/{maLop}/so-lien-lac/anh", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<SoLienLacLopDto> dangAnh(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                                @RequestParam LocalDate ngay, @RequestParam(required = false) List<Integer> dsMaTre,
                                                @RequestPart("files") List<MultipartFile> files) {
        return ApiResponse.ok("Đã đăng " + files.size() + " ảnh",
                soLienLacService.dangAnh(NguoiDungHienTai.tu(jwt), maLop, ngay, dsMaTre, files));
    }

    @DeleteMapping("/api/giao-vien/lop/{maLop}/so-lien-lac/{maTre}/anh")
    public ApiResponse<SoLienLacLopDto> xoaAnh(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                               @PathVariable Integer maTre, @RequestParam LocalDate ngay,
                                               @RequestParam String url) {
        return ApiResponse.ok("Đã gỡ ảnh", soLienLacService.xoaAnh(NguoiDungHienTai.tu(jwt), maLop, maTre, ngay, url));
    }

    // ------------------------------------------------------------ Phụ huynh

    @GetMapping("/api/phu-huynh/con/{maTre}/so-lien-lac")
    public ApiResponse<List<SoLienLacDto>> cuaCon(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre,
                                                  @RequestParam(required = false)
                                                  @DateTimeFormat(pattern = "yyyy-MM") YearMonth thang) {
        return ApiResponse.ok(soLienLacService.thangCuaCon(NguoiDungHienTai.tu(jwt), maTre, thang));
    }

    @PutMapping("/api/phu-huynh/con/{maTre}/so-lien-lac/{maNhatKy}/phan-hoi")
    public ApiResponse<SoLienLacDto> phanHoi(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre,
                                             @PathVariable Integer maNhatKy, @Valid @RequestBody PhanHoiRequest req) {
        return ApiResponse.ok("Đã gửi phản hồi", soLienLacService.phanHoi(NguoiDungHienTai.tu(jwt), maTre, maNhatKy, req));
    }

    @GetMapping("/api/phu-huynh/con/{maTre}/album")
    public ApiResponse<List<AnhAlbumDto>> album(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre) {
        return ApiResponse.ok(soLienLacService.albumCuaCon(NguoiDungHienTai.tu(jwt), maTre));
    }
}
