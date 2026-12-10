package com.mamnon.dto.giaovien;

import java.util.List;

/**
 * Bảng điểm danh cả tháng của lớp (hàng: trẻ, cột: ngày). Chỉ gửi các ô đã điểm danh.
 * soBuaAn: số ngày có mặt và ăn bán trú (căn cứ tính tiền ăn).
 */
public record BangDiemDanhThangDto(Integer maLop, String tenLop, String thang, int soNgay, List<Hang> ds) {

    public record Hang(Integer maTre, String maHocSinh, String hoTen, boolean conTrongLop, List<O> ngay,
                       long soCoMat, long soVangCoPhep, long soVangKhongPhep, long soBuaAn) {
    }

    public record O(int ngay, String trangThai, boolean coAnBanTru) {
    }
}
