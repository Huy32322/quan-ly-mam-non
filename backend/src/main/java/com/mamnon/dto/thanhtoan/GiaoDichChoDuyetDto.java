package com.mamnon.dto.thanhtoan;

import com.mamnon.dto.hocphi.HoaDonDto;

/**
 * 1 dòng hàng đợi duyệt của Admin: giao dịch + hóa đơn + người gửi.
 * noiDungChuyenKhoan: nội dung chuyển khoản đúng của hóa đơn để đối chiếu với sao kê ngân hàng.
 */
public record GiaoDichChoDuyetDto(GiaoDichDto giaoDich, HoaDonDto hoaDon, String noiDungChuyenKhoan, String tenPhuHuynh,
                                  String soDienThoai) {
}
