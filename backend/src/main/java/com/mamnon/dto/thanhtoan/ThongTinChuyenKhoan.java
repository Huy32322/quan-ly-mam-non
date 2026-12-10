package com.mamnon.dto.thanhtoan;

import java.math.BigDecimal;

/**
 * Thông tin chuyển khoản 1 hóa đơn. noiDung: nội dung chuyển khoản không dấu để nhà trường đối soát.
 * anhQr: URL ảnh VietQR (img.vietqr.io) đã điền sẵn số tiền + nội dung.
 */
public record ThongTinChuyenKhoan(String tenNganHang, String soTaiKhoan, String chuTaiKhoan, BigDecimal soTien,
                                  String noiDung, String anhQr) {
}
