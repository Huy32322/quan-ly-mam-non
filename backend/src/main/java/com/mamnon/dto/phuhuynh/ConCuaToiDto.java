package com.mamnon.dto.phuhuynh;

import com.mamnon.entity.DiemDanh;
import com.mamnon.entity.LopHoc;
import com.mamnon.entity.TreEm;

import java.time.LocalDate;

/** Con của phụ huynh đang đăng nhập. */
public record ConCuaToiDto(Integer maTre, String maHocSinh, String hoTen, String biDanh, LocalDate ngaySinh,
                           String gioiTinh, String anhDaiDien, String tienSuDiUng, String trangThaiHoc,
                           Integer maLop, String tenLop, String tenKhoi, String tenNamHoc,
                           DiemDanhCuaConDto diemDanhHomNay) {

    /** homNay: điểm danh hôm nay của bé, null nếu giáo viên chưa điểm danh. */
    public static ConCuaToiDto from(TreEm t, DiemDanh homNay) {
        LopHoc l = t.getLopHienTai();
        return new ConCuaToiDto(t.getMaTre(), t.getMaHocSinh(), t.getHoTen(), t.getBiDanh(), t.getNgaySinh(),
                t.getGioiTinh(), t.getAnhDaiDien(), t.getTienSuDiUng(), t.getTrangThaiHoc(),
                l.getMaLop(), l.getTenLop(), l.getKhoi().getTenKhoi(), l.getNamHoc().getTenNamHoc(),
                homNay == null ? null : DiemDanhCuaConDto.from(homNay));
    }
}
