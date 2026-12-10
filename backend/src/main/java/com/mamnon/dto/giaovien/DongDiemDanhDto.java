package com.mamnon.dto.giaovien;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.mamnon.entity.DiemDanh;

import java.time.LocalTime;

/**
 * Một trẻ trong bảng điểm danh 1 ngày. trangThai = null: chưa điểm danh.
 * coDonNghi: phụ huynh có đơn nghỉ đã được xác nhận phủ ngày này (gợi ý "Vắng có phép").
 */
public record DongDiemDanhDto(TreTrongLopDto tre, boolean coDonNghi,
                              Integer maDiemDanh, String trangThai,
                              @JsonFormat(pattern = "HH:mm") LocalTime gioDen,
                              @JsonFormat(pattern = "HH:mm") LocalTime gioVe,
                              String nguoiDon, Boolean coAnBanTru, String nguoiCapNhat) {

    public static DongDiemDanhDto from(TreTrongLopDto tre, boolean coDonNghi, DiemDanh d) {
        if (d == null) {
            return new DongDiemDanhDto(tre, coDonNghi, null, null, null, null, null, null, null);
        }
        return new DongDiemDanhDto(tre, coDonNghi, d.getMaDiemDanh(), d.getTrangThai(), d.getGioDen(), d.getGioVe(),
                d.getNguoiDon(), d.getCoAnBanTru(), d.getNguoiCapNhat().getHoTen());
    }
}
