package com.mamnon.dto.dontu;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Giáo viên duyệt đơn. ghiChu (tùy chọn) gửi kèm thông báo cho phụ huynh, VD lý do từ chối. */
public record XuLyDonNghiRequest(
        @NotBlank(message = "Vui lòng chọn kết quả")
        @Pattern(regexp = "Đã xác nhận|Từ chối", message = "Kết quả phải là Đã xác nhận hoặc Từ chối") String trangThai,
        @Size(max = 300, message = "Ghi chú tối đa 300 ký tự") String ghiChu) {
}
