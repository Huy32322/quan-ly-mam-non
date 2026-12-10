package com.mamnon.dto.hocphi;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** dangApDung bỏ trống = đang áp dụng. Đơn giá làm tròn đồng (không có xu). */
public record LuuKhoanThuRequest(
        @NotBlank(message = "Vui lòng nhập tên khoản thu") @Size(max = 100, message = "Tên tối đa 100 ký tự")
        String tenKhoanThu,
        @NotNull(message = "Vui lòng chọn cách tính")
        @Pattern(regexp = "CoDinhThang|TheoNgayAn", message = "Cách tính không hợp lệ")
        String loaiTinhPhi,
        @NotNull(message = "Vui lòng nhập đơn giá")
        @DecimalMin(value = "0", message = "Đơn giá không được âm")
        @DecimalMax(value = "100000000", message = "Đơn giá tối đa 100.000.000 đ")
        @Digits(integer = 9, fraction = 0, message = "Đơn giá tính theo đồng, không có phần lẻ")
        BigDecimal donGia,
        Boolean dangApDung) {
}
