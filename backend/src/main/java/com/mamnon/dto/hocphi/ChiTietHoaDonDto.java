package com.mamnon.dto.hocphi;

import com.mamnon.entity.ChiTietHoaDon;

import java.math.BigDecimal;

public record ChiTietHoaDonDto(Integer maKhoanThu, String tenKhoanThu, String loaiTinhPhi, int soLuong,
                               BigDecimal donGiaApDung, BigDecimal thanhTien) {

    public static ChiTietHoaDonDto from(ChiTietHoaDon c) {
        return new ChiTietHoaDonDto(c.getKhoanThu().getMaKhoanThu(), c.getKhoanThu().getTenKhoanThu(),
                c.getKhoanThu().getLoaiTinhPhi(), c.getSoLuong(), c.getDonGiaApDung(), c.getThanhTien());
    }
}
