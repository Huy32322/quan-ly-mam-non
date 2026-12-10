package com.mamnon.dto.giaovien;

import com.mamnon.entity.PhuHuynh;
import com.mamnon.entity.TreEm;

import java.time.LocalDate;

/** Trẻ trong lớp, kèm liên hệ phụ huynh và người được phép đưa đón (giáo viên cần khi trả trẻ). */
public record TreTrongLopDto(Integer maTre, String maHocSinh, String hoTen, String biDanh, LocalDate ngaySinh,
                             String gioiTinh, String anhDaiDien, String tienSuDiUng, String nguoiDuaDonChoPhep,
                             String tenPhuHuynh, String quanHePhuHuynh, String sdtPhuHuynh) {

    public static TreTrongLopDto from(TreEm t) {
        PhuHuynh p = t.getPhuHuynh();
        return new TreTrongLopDto(t.getMaTre(), t.getMaHocSinh(), t.getHoTen(), t.getBiDanh(), t.getNgaySinh(),
                t.getGioiTinh(), t.getAnhDaiDien(), t.getTienSuDiUng(), t.getNguoiDuaDonChoPhep(),
                p.getHoTen(), p.getQuanHeVoiTre(), p.getTaiKhoan().getSoDienThoai());
    }
}
