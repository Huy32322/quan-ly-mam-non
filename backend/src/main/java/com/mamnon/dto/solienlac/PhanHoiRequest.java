package com.mamnon.dto.solienlac;

import jakarta.validation.constraints.Size;

/** Phụ huynh phản hồi sổ liên lạc. Để trống = xóa phản hồi. */
public record PhanHoiRequest(@Size(max = 500, message = "Phản hồi tối đa 500 ký tự") String phanHoi) {
}
