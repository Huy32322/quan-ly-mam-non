package com.mamnon.dto.dontu;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TaoDonNghiRequest(
        @NotNull(message = "Vui lòng chọn ngày bắt đầu nghỉ") LocalDate tuNgay,
        @NotNull(message = "Vui lòng chọn ngày kết thúc") LocalDate denNgay,
        @NotBlank(message = "Vui lòng nhập lý do") @Size(max = 500, message = "Lý do tối đa 500 ký tự") String lyDo) {
}
