package com.mamnon.dto.auth;

/** Thông tin người dùng trả về sau đăng nhập / làm mới phiên (không chứa dữ liệu nhạy cảm). */
public record NguoiDungDto(
        Integer maTaiKhoan,
        String tenDangNhap,
        String vaiTro,
        String hoTen,
        String anhDaiDien,
        Integer maGiaoVien,
        Integer maPhuHuynh) {
}
