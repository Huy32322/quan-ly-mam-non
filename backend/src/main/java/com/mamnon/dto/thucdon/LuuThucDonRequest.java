package com.mamnon.dto.thucdon;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Tạo / sửa thực đơn 1 ngày của 1 khối (mỗi khối mỗi ngày 1 thực đơn). */
public record LuuThucDonRequest(
        @NotNull(message = "Vui lòng chọn khối") Integer maKhoi,
        @NotNull(message = "Vui lòng chọn ngày") LocalDate ngayApDung,
        @NotBlank(message = "Vui lòng nhập bữa sáng") @Size(max = 255, message = "Tối đa 255 ký tự") String buaSang,
        @NotBlank(message = "Vui lòng nhập bữa trưa") @Size(max = 255, message = "Tối đa 255 ký tự") String buaTrua,
        @NotBlank(message = "Vui lòng nhập bữa xế") @Size(max = 255, message = "Tối đa 255 ký tự") String buaXe,
        @Positive(message = "Calo phải lớn hơn 0") @Max(value = 3000, message = "Calo tối đa 3000") Integer tongCalo,
        @Size(max = 255, message = "Ghi chú tối đa 255 ký tự") String ghiChu) {
}
