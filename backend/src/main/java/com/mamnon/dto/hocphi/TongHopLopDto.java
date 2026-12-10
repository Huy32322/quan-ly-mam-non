package com.mamnon.dto.hocphi;

import java.math.BigDecimal;

/**
 * Tổng hợp học phí 1 lớp trong tháng. siSo: số trẻ đang học hiện tại của lớp.
 * daThu: tổng tiền các hóa đơn "Đã thanh toán"; conLai = tongPhaiThu - daThu.
 */
public record TongHopLopDto(Integer maLop, String tenLop, String tenKhoi, long siSo, int soHoaDon,
                            BigDecimal tongPhaiThu, BigDecimal daThu, BigDecimal conLai,
                            int soChuaThanhToan, int soChoXacNhan, int soDaThanhToan) {
}
