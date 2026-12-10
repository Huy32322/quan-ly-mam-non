package com.mamnon.dto.admin;

import com.mamnon.entity.LopHoc;
import com.mamnon.entity.PhuHuynh;
import com.mamnon.entity.TreEm;

import java.time.LocalDate;

/** Hồ sơ trẻ cho admin (kèm lớp hiện tại và phụ huynh quản lý hồ sơ). */
public record TreEmDto(Integer maTre, String maHocSinh, String hoTen, String biDanh, LocalDate ngaySinh,
                       String gioiTinh, String anhDaiDien, String tienSuDiUng, String nguoiDuaDonChoPhep,
                       String trangThaiHoc,
                       Integer maPhuHuynh, String tenPhuHuynh, String quanHePhuHuynh, String sdtPhuHuynh,
                       Integer maLop, String tenLop, String tenKhoi, Integer maNamHoc, String tenNamHoc) {

    public static TreEmDto from(TreEm t) {
        PhuHuynh p = t.getPhuHuynh();
        LopHoc l = t.getLopHienTai();
        return new TreEmDto(t.getMaTre(), t.getMaHocSinh(), t.getHoTen(), t.getBiDanh(), t.getNgaySinh(),
                t.getGioiTinh(), t.getAnhDaiDien(), t.getTienSuDiUng(), t.getNguoiDuaDonChoPhep(), t.getTrangThaiHoc(),
                p.getMaPhuHuynh(), p.getHoTen(), p.getQuanHeVoiTre(), p.getTaiKhoan().getSoDienThoai(),
                l.getMaLop(), l.getTenLop(), l.getKhoi().getTenKhoi(), l.getNamHoc().getMaNamHoc(), l.getNamHoc().getTenNamHoc());
    }
}
