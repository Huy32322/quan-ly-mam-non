package com.mamnon.dto.suckhoe;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Lưu số đo nhiều trẻ một lần (chỉ gửi trẻ vừa nhập / sửa). danhGiaTheChat bỏ trống = tự đánh giá theo BMI.
 */
public record LuuSucKhoeRequest(
        @NotNull(message = "Vui lòng chọn ngày đo") LocalDate ngay,
        @NotEmpty(message = "Chưa nhập số đo cho trẻ nào") @Size(max = 100, message = "Tối đa 100 trẻ mỗi lần")
        List<@Valid Muc> ds) {

    public record Muc(
            @NotNull(message = "Thiếu mã trẻ") Integer maTre,
            @NotNull(message = "Vui lòng nhập chiều cao")
            @DecimalMin(value = "40", message = "Chiều cao phải từ 40 cm")
            @DecimalMax(value = "150", message = "Chiều cao tối đa 150 cm")
            @Digits(integer = 3, fraction = 1, message = "Chiều cao lấy 1 chữ số thập phân") BigDecimal chieuCaoCm,
            @NotNull(message = "Vui lòng nhập cân nặng")
            @DecimalMin(value = "5", message = "Cân nặng phải từ 5 kg")
            @DecimalMax(value = "60", message = "Cân nặng tối đa 60 kg")
            @Digits(integer = 2, fraction = 2, message = "Cân nặng lấy tối đa 2 chữ số thập phân") BigDecimal canNangKg,
            @Size(max = 100, message = "Đánh giá tối đa 100 ký tự") String danhGiaTheChat) {
    }
}
