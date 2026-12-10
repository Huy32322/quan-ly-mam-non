package com.mamnon.dto.admin;

import com.mamnon.entity.GiaoVien;
import com.mamnon.entity.TaiKhoan;

import java.time.LocalDate;
import java.util.List;

/** Giáo viên + tài khoản đăng nhập (không có mật khẩu/refresh token) + các lớp phụ trách trong năm hiện hành. */
public record GiaoVienDto(Integer maGiaoVien, Integer maTaiKhoan, String tenDangNhap, String hoTen,
                          LocalDate ngaySinh, String gioiTinh, String chuyenMon, LocalDate ngayVaoLam,
                          String email, String soDienThoai, boolean hoatDong, List<String> lopPhuTrach) {

    public static GiaoVienDto from(GiaoVien g, List<String> lopPhuTrach) {
        TaiKhoan t = g.getTaiKhoan();
        return new GiaoVienDto(g.getMaGiaoVien(), t.getMaTaiKhoan(), t.getTenDangNhap(), g.getHoTen(),
                g.getNgaySinh(), g.getGioiTinh(), g.getChuyenMon(), g.getNgayVaoLam(),
                t.getEmail(), t.getSoDienThoai(), Boolean.TRUE.equals(t.getTrangThai()), lopPhuTrach);
    }
}
