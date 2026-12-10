package com.mamnon.dto.phuhuynh;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.mamnon.entity.DiemDanh;

import java.time.LocalDate;
import java.time.LocalTime;

/** Một ngày điểm danh của con (phụ huynh xem; không có tên giáo viên cập nhật). */
public record DiemDanhCuaConDto(LocalDate ngay, String trangThai,
                                @JsonFormat(pattern = "HH:mm") LocalTime gioDen,
                                @JsonFormat(pattern = "HH:mm") LocalTime gioVe,
                                String nguoiDon, boolean coAnBanTru) {

    public static DiemDanhCuaConDto from(DiemDanh d) {
        return new DiemDanhCuaConDto(d.getNgayDiemDanh(), d.getTrangThai(), d.getGioDen(), d.getGioVe(),
                d.getNguoiDon(), Boolean.TRUE.equals(d.getCoAnBanTru()));
    }
}
