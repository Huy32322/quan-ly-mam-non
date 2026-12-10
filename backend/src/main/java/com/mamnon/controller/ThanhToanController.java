package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.dto.thanhtoan.*;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.NhacHocPhiService;
import com.mamnon.service.ThanhToanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/** Thanh toán học phí: VietQR + biên lai chuyển khoản (Phụ huynh), duyệt / từ chối / tiền mặt / nhắc hạn (Admin), biên lai PDF. */
@RestController
@RequiredArgsConstructor
public class ThanhToanController {

    private final ThanhToanService thanhToanService;
    private final NhacHocPhiService nhacHocPhiService;

    // ------------------------------------------------------------ Phụ huynh

    @GetMapping("/api/phu-huynh/con/{maTre}/hoa-don/{maHoaDon}/thanh-toan")
    public ApiResponse<ThanhToanHoaDonDto> thongTin(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre,
                                                    @PathVariable Integer maHoaDon) {
        return ApiResponse.ok(thanhToanService.thongTin(NguoiDungHienTai.tu(jwt), maTre, maHoaDon));
    }

    /** multipart: anh (ảnh chụp màn hình chuyển khoản, bắt buộc), ghiChu (tùy chọn). */
    @PostMapping(path = "/api/phu-huynh/con/{maTre}/hoa-don/{maHoaDon}/bien-lai", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ThanhToanHoaDonDto> guiBienLai(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre,
                                                      @PathVariable Integer maHoaDon,
                                                      @RequestPart(value = "anh", required = false) MultipartFile anh,
                                                      @RequestParam(required = false) String ghiChu) {
        return ApiResponse.ok("Đã gửi biên lai, nhà trường sẽ xác nhận sớm",
                thanhToanService.guiBienLai(NguoiDungHienTai.tu(jwt), maTre, maHoaDon, anh, ghiChu));
    }

    @GetMapping("/api/phu-huynh/con/{maTre}/hoa-don/{maHoaDon}/bien-lai.pdf")
    public ResponseEntity<byte[]> bienLaiCuaCon(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maTre,
                                                @PathVariable Integer maHoaDon) {
        return pdf(thanhToanService.bienLaiCuaCon(NguoiDungHienTai.tu(jwt), maTre, maHoaDon));
    }

    // ------------------------------------------------------------ Admin

    @GetMapping("/api/admin/hoc-phi/giao-dich/cho-duyet")
    public ApiResponse<List<GiaoDichChoDuyetDto>> choDuyet() {
        return ApiResponse.ok(thanhToanService.choDuyet());
    }

    @GetMapping("/api/admin/hoc-phi/giao-dich/cho-duyet/dem")
    public ApiResponse<Map<String, Long>> demChoDuyet() {
        return ApiResponse.ok(Map.of("soLuong", thanhToanService.demChoDuyet()));
    }

    @GetMapping("/api/admin/hoc-phi/hoa-don/{maHoaDon}/giao-dich")
    public ApiResponse<List<GiaoDichDto>> lichSu(@PathVariable Integer maHoaDon) {
        return ApiResponse.ok(thanhToanService.lichSu(maHoaDon));
    }

    @PostMapping("/api/admin/hoc-phi/giao-dich/{maGiaoDich}/xac-nhan")
    public ApiResponse<Void> xacNhan(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maGiaoDich) {
        thanhToanService.xacNhanGiaoDich(maGiaoDich, NguoiDungHienTai.tu(jwt).maTaiKhoan());
        return ApiResponse.ok("Đã xác nhận thanh toán", null);
    }

    @PostMapping("/api/admin/hoc-phi/giao-dich/{maGiaoDich}/tu-choi")
    public ApiResponse<Void> tuChoi(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maGiaoDich,
                                    @Valid @RequestBody TuChoiRequest req) {
        thanhToanService.tuChoiGiaoDich(maGiaoDich, NguoiDungHienTai.tu(jwt).maTaiKhoan(), req.lyDo());
        return ApiResponse.ok("Đã từ chối biên lai", null);
    }

    @PostMapping("/api/admin/hoc-phi/hoa-don/{maHoaDon}/tien-mat")
    public ApiResponse<Void> thuTienMat(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer maHoaDon,
                                        @Valid @RequestBody(required = false) ThuTienMatRequest req) {
        thanhToanService.thuTienMat(maHoaDon, NguoiDungHienTai.tu(jwt).maTaiKhoan(), req == null ? null : req.ghiChu());
        return ApiResponse.ok("Đã thu tiền mặt", null);
    }

    @GetMapping("/api/admin/hoc-phi/hoa-don/{maHoaDon}/bien-lai.pdf")
    public ResponseEntity<byte[]> bienLaiAdmin(@PathVariable Integer maHoaDon) {
        return pdf(thanhToanService.bienLaiAdmin(maHoaDon));
    }

    /** Chạy ngay việc nhắc hạn (bình thường tự chạy mỗi sáng). */
    @PostMapping("/api/admin/hoc-phi/nhac-han")
    public ApiResponse<Map<String, Integer>> nhacHan() {
        int so = nhacHocPhiService.nhacHan();
        return ApiResponse.ok(so == 0 ? "Không có hóa đơn nào cần nhắc hôm nay" : "Đã gửi " + so + " thông báo nhắc hạn",
                Map.of("soThu", so));
    }

    private static ResponseEntity<byte[]> pdf(ThanhToanService.FilePdf f) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(f.tenFile()).build().toString())
                .body(f.noiDung());
    }
}
