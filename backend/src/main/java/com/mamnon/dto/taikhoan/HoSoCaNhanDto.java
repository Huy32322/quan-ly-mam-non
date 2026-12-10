package com.mamnon.dto.taikhoan;

import com.mamnon.entity.GiaoVien;
import com.mamnon.entity.PhuHuynh;
import com.mamnon.entity.TaiKhoan;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Hồ sơ của chính người đăng nhập. Trường theo vai trò để null nếu không áp dụng. */
public record HoSoCaNhanDto(Integer maTaiKhoan, String tenDangNhap, String vaiTro, String hoTen, String email,
                            String soDienThoai, String anhDaiDien, LocalDateTime ngayTao,
                            // Giáo viên
                            String gioiTinh, LocalDate ngaySinh, String chuyenMon, LocalDate ngayVaoLam,
                            // Phụ huynh
                            String quanHeVoiTre, String ngheNghiep, String diaChi) {

    public static HoSoCaNhanDto admin(TaiKhoan tk) {
        return new HoSoCaNhanDto(tk.getMaTaiKhoan(), tk.getTenDangNhap(), tk.getVaiTro().getTenVaiTro(), "Quản trị viên",
                tk.getEmail(), tk.getSoDienThoai(), tk.getAnhDaiDien(), tk.getNgayTao(),
                null, null, null, null, null, null, null);
    }

    public static HoSoCaNhanDto giaoVien(TaiKhoan tk, GiaoVien gv) {
        return new HoSoCaNhanDto(tk.getMaTaiKhoan(), tk.getTenDangNhap(), tk.getVaiTro().getTenVaiTro(), gv.getHoTen(),
                tk.getEmail(), tk.getSoDienThoai(), tk.getAnhDaiDien(), tk.getNgayTao(),
                gv.getGioiTinh(), gv.getNgaySinh(), gv.getChuyenMon(), gv.getNgayVaoLam(), null, null, null);
    }

    public static HoSoCaNhanDto phuHuynh(TaiKhoan tk, PhuHuynh ph) {
        return new HoSoCaNhanDto(tk.getMaTaiKhoan(), tk.getTenDangNhap(), tk.getVaiTro().getTenVaiTro(), ph.getHoTen(),
                tk.getEmail(), tk.getSoDienThoai(), tk.getAnhDaiDien(), tk.getNgayTao(),
                null, null, null, null, ph.getQuanHeVoiTre(), ph.getNgheNghiep(), ph.getDiaChi());
    }
}
