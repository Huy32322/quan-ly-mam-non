package com.mamnon.dto.hocphi;

import com.mamnon.entity.DanhMucKhoanThu;

import java.math.BigDecimal;

/** daSuDung: đã nằm trong ít nhất 1 hóa đơn (không xóa được, chỉ ngừng áp dụng). */
public record KhoanThuDto(Integer maKhoanThu, String tenKhoanThu, String loaiTinhPhi, BigDecimal donGia,
                          boolean dangApDung, boolean daSuDung) {

    public static KhoanThuDto from(DanhMucKhoanThu k, boolean daSuDung) {
        return new KhoanThuDto(k.getMaKhoanThu(), k.getTenKhoanThu(), k.getLoaiTinhPhi(), k.getDonGia(),
                Boolean.TRUE.equals(k.getDangApDung()), daSuDung);
    }
}
