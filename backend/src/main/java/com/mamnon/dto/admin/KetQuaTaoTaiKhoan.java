package com.mamnon.dto.admin;

/**
 * Kết quả tạo tài khoản / đặt lại mật khẩu.
 * matKhauTam: mật khẩu do hệ thống sinh, CHỈ trả về một lần này (CSDL chỉ lưu BCrypt); null nếu admin tự đặt.
 */
public record KetQuaTaoTaiKhoan<T>(T hoSo, String tenDangNhap, String matKhauTam) {
}
