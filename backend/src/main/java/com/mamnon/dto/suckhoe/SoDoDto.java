package com.mamnon.dto.suckhoe;

import com.mamnon.entity.SucKhoeDinhKy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** 1 lần đo chiều cao / cân nặng. tuoiThang: tháng tuổi của trẻ tại ngày đo. */
public record SoDoDto(Integer maSucKhoe, LocalDate ngayDo, long tuoiThang, BigDecimal chieuCaoCm, BigDecimal canNangKg,
                      BigDecimal chiSoBMI, String danhGiaTheChat) {

    public static SoDoDto from(SucKhoeDinhKy s, LocalDate ngaySinh) {
        return new SoDoDto(s.getMaSucKhoe(), s.getNgayDo(), ChronoUnit.MONTHS.between(ngaySinh, s.getNgayDo()),
                s.getChieuCaoCm(), s.getCanNangKg(), s.getChiSoBMI(), s.getDanhGiaTheChat());
    }
}
