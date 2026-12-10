package com.mamnon.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Tài khoản nhận học phí, dùng để tạo mã VietQR (img.vietqr.io). Giá trị mặc định trong application.yml
 * là tài khoản MINH HỌA; deploy thật phải đặt các biến VIETQR_*.
 *
 * @param nganHang     mã BIN (VD 970422) hoặc mã ngắn của ngân hàng (VD MB) theo danh sách của VietQR
 * @param tenNganHang  tên hiển thị cho phụ huynh
 * @param mauQr        mẫu ảnh của img.vietqr.io: compact, compact2, qr_only, print
 */
@ConfigurationProperties(prefix = "app.thanh-toan")
public record ThanhToanProperties(String nganHang, String tenNganHang, String soTaiKhoan, String chuTaiKhoan,
                                  String mauQr) {
}
