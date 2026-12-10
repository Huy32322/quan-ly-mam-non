package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.dto.TrangDto;
import com.mamnon.dto.publicsite.TinCongKhaiDto;
import com.mamnon.dto.thongbao.DotGuiDto;
import com.mamnon.dto.thongbao.GuiThongBaoRequest;
import com.mamnon.dto.thongbao.TinTucRequest;
import com.mamnon.service.ThongBaoService;
import com.mamnon.service.ThongBaoService.DoiTuong;
import com.mamnon.service.ThongBaoService.PhamViGui;
import com.mamnon.service.TinTucService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Admin: tin trang chủ (công khai) và thông báo nội bộ gửi theo phạm vi (toàn trường / khối / lớp). */
@Validated
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminThongBaoController {

    private final TinTucService tinTucService;
    private final ThongBaoService thongBaoService;

    // ------------------------------------------------------------------ Tin trang chủ

    @GetMapping("/tin-tuc")
    public ApiResponse<TrangDto<TinCongKhaiDto>> dsTinTuc(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Trang không hợp lệ") int trang,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Kích thước trang tối thiểu là 1")
            @Max(value = 100, message = "Kích thước trang tối đa là 100") int kichThuoc) {
        return ApiResponse.ok(tinTucService.danhSach(trang, kichThuoc));
    }

    @PostMapping("/tin-tuc")
    public ApiResponse<TinCongKhaiDto> dangTin(@Valid @RequestBody TinTucRequest req) {
        return ApiResponse.ok("Đã đăng tin lên trang chủ", tinTucService.dang(req));
    }

    @PutMapping("/tin-tuc/{maThongBao}")
    public ApiResponse<TinCongKhaiDto> suaTin(@PathVariable Integer maThongBao, @Valid @RequestBody TinTucRequest req) {
        return ApiResponse.ok("Đã lưu tin", tinTucService.sua(maThongBao, req));
    }

    @DeleteMapping("/tin-tuc/{maThongBao}")
    public ApiResponse<Void> xoaTin(@PathVariable Integer maThongBao) {
        tinTucService.xoa(maThongBao);
        return ApiResponse.ok("Đã xóa tin", null);
    }

    // ------------------------------------------------------------------ Thông báo nội bộ

    @PostMapping("/thong-bao")
    public ApiResponse<Map<String, Integer>> gui(@Valid @RequestBody GuiThongBaoRequest req) {
        var kq = thongBaoService.gui(req.tieuDe().trim(), req.noiDung().trim(), HangSo.LoaiThongBao.NOI_BO,
                phamVi(req.phamVi(), req.maKhoi(), req.maLop()), DoiTuong.valueOf(req.doiTuong()));
        return ApiResponse.ok("Đã gửi thông báo tới " + kq.soNguoiNhan() + " người",
                Map.of("soNguoiNhan", kq.soNguoiNhan()));
    }

    @GetMapping("/thong-bao/so-nguoi-nhan")
    public ApiResponse<Map<String, Integer>> soNguoiNhan(
            @RequestParam @Pattern(regexp = "TOAN_TRUONG|KHOI|LOP", message = "Phạm vi gửi không hợp lệ") String phamVi,
            @RequestParam(required = false) Integer maKhoi,
            @RequestParam(required = false) Integer maLop,
            @RequestParam @Pattern(regexp = "PHU_HUYNH|GIAO_VIEN|TAT_CA", message = "Người nhận không hợp lệ") String doiTuong) {
        return ApiResponse.ok(Map.of("soNguoiNhan",
                thongBaoService.demNguoiNhan(phamVi(phamVi, maKhoi, maLop), DoiTuong.valueOf(doiTuong))));
    }

    @GetMapping("/thong-bao/dot-gui")
    public ApiResponse<TrangDto<DotGuiDto>> dsDotGui(
            @RequestParam(required = false)
            @Pattern(regexp = "NoiBo|DiemDanh|HocPhi|DanThuoc", message = "Loại thông báo không hợp lệ") String loai,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Trang không hợp lệ") int trang,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Kích thước trang tối thiểu là 1")
            @Max(value = 100, message = "Kích thước trang tối đa là 100") int kichThuoc) {
        return ApiResponse.ok(thongBaoService.dsDotGui(loai, trang, kichThuoc));
    }

    private static PhamViGui phamVi(String phamVi, Integer maKhoi, Integer maLop) {
        return switch (phamVi) {
            case "KHOI" -> {
                if (maKhoi == null) {
                    throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng chọn khối", Map.of("maKhoi", "Vui lòng chọn khối"));
                }
                yield PhamViGui.khoi(maKhoi);
            }
            case "LOP" -> {
                if (maLop == null) {
                    throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng chọn lớp", Map.of("maLop", "Vui lòng chọn lớp"));
                }
                yield PhamViGui.lop(maLop);
            }
            default -> PhamViGui.toanTruong();
        };
    }
}
