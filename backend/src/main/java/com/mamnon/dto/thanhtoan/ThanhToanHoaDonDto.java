package com.mamnon.dto.thanhtoan;

import com.mamnon.dto.hocphi.HoaDonDto;

import java.util.List;

/**
 * Màn hình thanh toán 1 hóa đơn của phụ huynh. chuyenKhoan null khi hóa đơn đã thanh toán.
 * guiBienLaiDuoc: hóa đơn "Chưa thanh toán" (đang chờ xác nhận / đã thu thì không gửi thêm).
 */
public record ThanhToanHoaDonDto(HoaDonDto hoaDon, ThongTinChuyenKhoan chuyenKhoan, boolean guiBienLaiDuoc,
                                 List<GiaoDichDto> dsGiaoDich) {
}
