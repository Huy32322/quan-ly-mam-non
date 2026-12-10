package com.mamnon.dto.dontu;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.mamnon.entity.DonDanThuoc;
import com.mamnon.entity.GiaoVien;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Đơn dặn thuốc (kèm dị ứng của trẻ để cô đối chiếu trước khi cho uống). */
public record DonThuocDto(Integer maDonThuoc, Integer maTre, String hoTenTre, String tienSuDiUng, String tenPhuHuynh,
                          LocalDate ngayApDung, String chiTietThuoc, String anhDonThuoc, String trangThaiUong,
                          @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime thoiGianChoUong,
                          String giaoVienXacNhan) {

    public static DonThuocDto from(DonDanThuoc d) {
        GiaoVien gv = d.getGiaoVienXacNhan();
        return new DonThuocDto(d.getMaDonThuoc(), d.getTreEm().getMaTre(), d.getTreEm().getHoTen(),
                d.getTreEm().getTienSuDiUng(), d.getPhuHuynh().getHoTen(), d.getNgayApDung(), d.getChiTietThuoc(),
                d.getAnhDonThuoc(), d.getTrangThaiUong(), d.getThoiGianChoUong(), gv == null ? null : gv.getHoTen());
    }
}
