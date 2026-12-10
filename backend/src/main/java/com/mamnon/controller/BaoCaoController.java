package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.thongke.TongQuanDto;
import com.mamnon.excel.BaoCaoExcelService;
import com.mamnon.excel.BaoCaoExcelService.FileExcel;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.ThongKeService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;

/**
 * Dashboard admin và báo cáo Excel. Phân quyền theo URL (SecurityConfig): /api/admin/** chỉ Admin,
 * /api/giao-vien/** chỉ Giáo viên (thêm kiểm tra lớp được phân công trong service).
 */
@RestController
@RequiredArgsConstructor
public class BaoCaoController {

    private final ThongKeService thongKeService;
    private final BaoCaoExcelService baoCaoExcelService;

    @GetMapping("/api/admin/thong-ke/tong-quan")
    public ApiResponse<TongQuanDto> tongQuan() {
        return ApiResponse.ok(thongKeService.tongQuan());
    }

    /** Bảng điểm danh tháng của 1 lớp bất kỳ; thang dạng 2026-12. */
    @GetMapping("/api/admin/bao-cao/diem-danh.xlsx")
    public ResponseEntity<byte[]> diemDanhAdmin(@RequestParam Integer maLop,
                                                @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth thang) {
        return excel(baoCaoExcelService.diemDanhThang(maLop, thang));
    }

    @GetMapping("/api/admin/bao-cao/hoa-don.xlsx")
    public ResponseEntity<byte[]> hoaDon(@RequestParam int thang, @RequestParam int nam,
                                         @RequestParam(required = false) Integer maLop) {
        return excel(baoCaoExcelService.hoaDonThang(thang, nam, maLop));
    }

    /** Cùng bộ lọc với màn hình Hồ sơ trẻ. */
    @GetMapping("/api/admin/bao-cao/tre-em.xlsx")
    public ResponseEntity<byte[]> danhSachTre(@RequestParam(required = false) Integer maNamHoc,
                                              @RequestParam(required = false) Integer maLop,
                                              @RequestParam(required = false) String trangThai,
                                              @RequestParam(required = false) String tuKhoa) {
        return excel(baoCaoExcelService.danhSachTre(maNamHoc, maLop, trangThai, tuKhoa));
    }

    /** Giáo viên: bảng điểm danh tháng của lớp mình phụ trách. */
    @GetMapping("/api/giao-vien/lop/{maLop}/diem-danh/thang.xlsx")
    public ResponseEntity<byte[]> diemDanhGiaoVien(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maLop,
                                                   @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth thang) {
        return excel(baoCaoExcelService.diemDanhThang(NguoiDungHienTai.tu(jwt), maLop, thang));
    }

    private static ResponseEntity<byte[]> excel(FileExcel f) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(FileExcel.kieu()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(f.tenFile()).build().toString())
                .body(f.noiDung());
    }
}
