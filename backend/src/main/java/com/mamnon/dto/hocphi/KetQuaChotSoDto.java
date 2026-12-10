package com.mamnon.dto.hocphi;

/**
 * soTaoMoi / soCapNhat / soKhongDoi: hóa đơn chưa thanh toán được lập mới, tính lại khác số cũ, tính lại vẫn như cũ.
 * soGiuNguyen: hóa đơn đã thanh toán hoặc đang có giao dịch (không tính lại).
 * soHuy: hóa đơn cũ chưa thanh toán mà nay không còn dữ liệu điểm danh (bị xóa).
 * soTreChuaDiemDanh: trẻ đang học của các lớp đã chốt nhưng chưa có ngày điểm danh nào trong tháng (không lập hóa đơn).
 */
public record KetQuaChotSoDto(int thang, int nam, int soLop, int soTaoMoi, int soCapNhat, int soKhongDoi,
                              int soGiuNguyen, int soHuy, int soTreChuaDiemDanh) {

    public String thongDiep() {
        StringBuilder sb = new StringBuilder("Đã chốt sổ tháng ").append(thang).append('/').append(nam)
                .append(" cho ").append(soLop).append(" lớp: ").append(soTaoMoi).append(" hóa đơn mới");
        if (soCapNhat > 0) sb.append(", ").append(soCapNhat).append(" hóa đơn tính lại");
        if (soGiuNguyen > 0) sb.append(", giữ nguyên ").append(soGiuNguyen).append(" hóa đơn đã thu / đang chờ xác nhận");
        if (soHuy > 0) sb.append(", hủy ").append(soHuy).append(" hóa đơn không còn ngày điểm danh");
        if (soTreChuaDiemDanh > 0) sb.append(". ").append(soTreChuaDiemDanh).append(" trẻ chưa có ngày điểm danh nào nên chưa lập hóa đơn");
        return sb.toString();
    }
}
