package com.mamnon.dto.dontu;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.mamnon.entity.DonXinNghi;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Đơn xin nghỉ. soNgayHoc: số ngày thứ 2-6 trong khoảng nghỉ (ngày được tính "Vắng có phép" khi duyệt). */
public record DonNghiDto(Integer maDonNghi, Integer maTre, String hoTenTre, String tenPhuHuynh, String sdtPhuHuynh,
                         LocalDate tuNgay, LocalDate denNgay, long soNgayHoc, String lyDo, String trangThaiDuyet,
                         @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime ngayGui) {

    public static DonNghiDto from(DonXinNghi d, long soNgayHoc) {
        return new DonNghiDto(d.getMaDonNghi(), d.getTreEm().getMaTre(), d.getTreEm().getHoTen(),
                d.getPhuHuynh().getHoTen(), d.getPhuHuynh().getTaiKhoan().getSoDienThoai(),
                d.getTuNgay(), d.getDenNgay(), soNgayHoc, d.getLyDo(), d.getTrangThaiDuyet(), d.getNgayGui());
    }
}
