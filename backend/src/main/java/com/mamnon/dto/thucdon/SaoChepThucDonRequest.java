package com.mamnon.dto.thucdon;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Sao chép thực đơn mọi khối từ tuần chứa tuTuan sang tuần chứa denTuan (chỉ điền ngày còn trống, chưa qua). */
public record SaoChepThucDonRequest(
        @NotNull(message = "Vui lòng chọn tuần nguồn") LocalDate tuTuan,
        @NotNull(message = "Vui lòng chọn tuần đích") LocalDate denTuan) {
}
