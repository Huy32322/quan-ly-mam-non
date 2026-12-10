package com.mamnon.dto.admin;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Độ tuổi tính bằng THÁNG, khớp CHECK trong CSDL (3..72). */
public record KhoiLopRequest(
        @NotBlank(message = "Vui lòng nhập tên khối") @Size(max = 50, message = "Tên khối tối đa 50 ký tự") String tenKhoi,
        @NotNull(message = "Vui lòng nhập độ tuổi từ")
        @Min(value = 3, message = "Độ tuổi tối thiểu là 3 tháng") @Max(value = 72, message = "Độ tuổi tối đa là 72 tháng") Integer doTuoiTu,
        @NotNull(message = "Vui lòng nhập độ tuổi đến")
        @Min(value = 3, message = "Độ tuổi tối thiểu là 3 tháng") @Max(value = 72, message = "Độ tuổi tối đa là 72 tháng") Integer doTuoiDen) {
}
