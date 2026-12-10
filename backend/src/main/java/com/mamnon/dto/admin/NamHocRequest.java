package com.mamnon.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record NamHocRequest(
        @NotBlank(message = "Vui lòng nhập tên năm học")
        @Pattern(regexp = "^\\d{4}-\\d{4}$", message = "Tên năm học có dạng 2026-2027") String tenNamHoc,
        @NotNull(message = "Vui lòng nhập ngày bắt đầu") LocalDate ngayBatDau,
        @NotNull(message = "Vui lòng nhập ngày kết thúc") LocalDate ngayKetThuc) {
}
