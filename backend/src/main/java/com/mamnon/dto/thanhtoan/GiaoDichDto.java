package com.mamnon.dto.thanhtoan;

import com.mamnon.entity.GiaoDichThanhToan;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 1 lần nộp tiền: chuyển khoản (kèm ảnh biên lai) hoặc tiền mặt. nguoiXacNhan: tên đăng nhập Admin đã duyệt / từ chối. */
public record GiaoDichDto(Integer maGiaoDich, Integer maHoaDon, String phuongThuc, BigDecimal soTien, String anhMinhChung,
                          String ghiChu, String trangThaiGiaoDich, LocalDateTime thoiGianTao, String nguoiXacNhan,
                          LocalDateTime thoiGianXacNhan) {

    public static GiaoDichDto from(GiaoDichThanhToan g) {
        return new GiaoDichDto(g.getMaGiaoDich(), g.getHoaDon().getMaHoaDon(), g.getPhuongThuc(), g.getSoTien(),
                g.getAnhMinhChung(), g.getGhiChu(), g.getTrangThaiGiaoDich(), g.getThoiGianTao(),
                g.getNguoiXacNhan() == null ? null : g.getNguoiXacNhan().getTenDangNhap(), g.getThoiGianXacNhan());
    }
}
