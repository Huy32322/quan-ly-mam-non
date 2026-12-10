package com.mamnon.dto.admin;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** maNamHoc chỉ dùng khi tạo; lớp đã tạo không chuyển sang năm học khác (lên lớp làm ở ngày 4). */
public record LopHocRequest(
        @NotBlank(message = "Vui lòng nhập tên lớp") @Size(max = 50, message = "Tên lớp tối đa 50 ký tự") String tenLop,
        @NotNull(message = "Vui lòng chọn khối") Integer maKhoi,
        Integer maNamHoc,
        @NotNull(message = "Vui lòng nhập sĩ số tối đa")
        @Min(value = 1, message = "Sĩ số tối đa phải lớn hơn 0") @Max(value = 60, message = "Sĩ số tối đa không quá 60") Integer siSoToiDa,
        @Size(max = 50, message = "Phòng học tối đa 50 ký tự") String phongHoc) {
}
