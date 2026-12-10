package com.mamnon.dto.giaovien;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/** Trả trẻ (điểm danh về). gioVe bỏ trống = giờ hiện tại (chỉ khi trả trẻ của hôm nay). */
public record TraTreRequest(
        @NotNull(message = "Vui lòng chọn ngày") LocalDate ngay,
        LocalTime gioVe,
        @NotBlank(message = "Vui lòng nhập người đón") @Size(max = 100, message = "Người đón tối đa 100 ký tự")
        String nguoiDon) {
}
