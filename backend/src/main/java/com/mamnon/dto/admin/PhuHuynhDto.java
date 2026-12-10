package com.mamnon.dto.admin;

import com.mamnon.entity.PhuHuynh;
import com.mamnon.entity.TaiKhoan;

/** Phụ huynh + tài khoản đăng nhập (không có mật khẩu/refresh token) + số con đang có hồ sơ. */
public record PhuHuynhDto(Integer maPhuHuynh, Integer maTaiKhoan, String tenDangNhap, String hoTen,
                          String quanHeVoiTre, String ngheNghiep, String diaChi,
                          String email, String soDienThoai, boolean hoatDong, long soCon) {

    public static PhuHuynhDto from(PhuHuynh p, long soCon) {
        TaiKhoan t = p.getTaiKhoan();
        return new PhuHuynhDto(p.getMaPhuHuynh(), t.getMaTaiKhoan(), t.getTenDangNhap(), p.getHoTen(),
                p.getQuanHeVoiTre(), p.getNgheNghiep(), p.getDiaChi(),
                t.getEmail(), t.getSoDienThoai(), Boolean.TRUE.equals(t.getTrangThai()), soCon);
    }
}
