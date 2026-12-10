package com.mamnon.dto.hocphi;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** maLop bỏ trống = mọi lớp của năm học chứa tháng. hanThanhToan bỏ trống = hạn mặc định (hóa đơn cũ giữ hạn cũ). */
public record ChotSoRequest(
        @NotNull(message = "Vui lòng chọn tháng") @Min(value = 1, message = "Tháng không hợp lệ")
        @Max(value = 12, message = "Tháng không hợp lệ") Integer thang,
        @NotNull(message = "Vui lòng chọn năm") @Min(value = 2020, message = "Năm không hợp lệ")
        @Max(value = 2100, message = "Năm không hợp lệ") Integer nam,
        Integer maLop,
        LocalDate hanThanhToan) {
}
