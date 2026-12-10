package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.TrangDto;
import com.mamnon.dto.admin.ChuyenLopRequest;
import com.mamnon.dto.admin.TrangThaiHocRequest;
import com.mamnon.dto.admin.TreEmDto;
import com.mamnon.dto.admin.TreEmRequest;
import com.mamnon.service.TreEmService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Admin: hồ sơ trẻ, xếp lớp / chuyển lớp / lên lớp, trạng thái học, ảnh đại diện. */
@Validated
@RestController
@RequestMapping("/api/admin/tre-em")
@RequiredArgsConstructor
public class AdminTreEmController {

    private final TreEmService treEmService;

    @GetMapping
    public ApiResponse<TrangDto<TreEmDto>> danhSach(
            @RequestParam(required = false) Integer maNamHoc,
            @RequestParam(required = false) Integer maLop,
            @RequestParam(required = false) String trangThai,
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Trang không hợp lệ") int trang,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Kích thước trang tối thiểu là 1")
            @Max(value = 100, message = "Kích thước trang tối đa là 100") int kichThuoc) {
        return ApiResponse.ok(treEmService.danhSach(maNamHoc, maLop, trangThai, tuKhoa, PageRequest.of(trang, kichThuoc)));
    }

    @GetMapping("/{maTre}")
    public ApiResponse<TreEmDto> chiTiet(@PathVariable Integer maTre) {
        return ApiResponse.ok(treEmService.chiTiet(maTre));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TreEmDto> tao(@Valid @RequestBody TreEmRequest req) {
        return ApiResponse.ok("Đã tạo hồ sơ trẻ", treEmService.tao(req));
    }

    @PutMapping("/{maTre}")
    public ApiResponse<TreEmDto> sua(@PathVariable Integer maTre, @Valid @RequestBody TreEmRequest req) {
        return ApiResponse.ok("Đã cập nhật hồ sơ trẻ", treEmService.sua(maTre, req));
    }

    @PostMapping(path = "/{maTre}/anh-dai-dien", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<TreEmDto> capNhatAnh(@PathVariable Integer maTre, @RequestPart("file") MultipartFile file) {
        return ApiResponse.ok("Đã cập nhật ảnh", treEmService.capNhatAnh(maTre, file));
    }

    @PostMapping("/chuyen-lop")
    public ApiResponse<List<TreEmDto>> chuyenLop(@Valid @RequestBody ChuyenLopRequest req) {
        return ApiResponse.ok("Đã chuyển lớp", treEmService.chuyenLop(req));
    }

    @PatchMapping("/trang-thai")
    public ApiResponse<List<TreEmDto>> doiTrangThai(@Valid @RequestBody TrangThaiHocRequest req) {
        return ApiResponse.ok("Đã cập nhật trạng thái học", treEmService.doiTrangThai(req.dsMaTre(), req.trangThaiHoc()));
    }
}
