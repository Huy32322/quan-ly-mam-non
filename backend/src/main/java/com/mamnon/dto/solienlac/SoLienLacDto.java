package com.mamnon.dto.solienlac;

import com.mamnon.entity.SoLienLacNgay;

import java.time.LocalDate;
import java.util.List;

/** Sổ liên lạc 1 ngày của 1 trẻ: giáo viên ghi ăn / ngủ / vệ sinh / nhận xét + ảnh, phụ huynh phản hồi. */
public record SoLienLacDto(Integer maNhatKy, Integer maTre, LocalDate ngay, String tinhTrangAn, String tinhTrangNgu,
                           String tinhTrangVeSinh, String nhanXetGiaoVien, String phanHoiPhuHuynh,
                           List<String> album, String tenGiaoVien) {

    public static SoLienLacDto from(SoLienLacNgay s, List<String> album) {
        return new SoLienLacDto(s.getMaNhatKy(), s.getTreEm().getMaTre(), s.getNgayGhiNhan(), s.getTinhTrangAn(),
                s.getTinhTrangNgu(), s.getTinhTrangVeSinh(), s.getNhanXetGiaoVien(), s.getPhanHoiPhuHuynh(),
                album, s.getGiaoVien().getHoTen());
    }
}
