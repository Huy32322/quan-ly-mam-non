package com.mamnon.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record PhanCongRequest(
        @NotNull(message = "Vui lòng chọn giáo viên") Integer maGiaoVien,
        @NotBlank(message = "Vui lòng chọn vai trò")
        @Pattern(regexp = "^(Giáo viên chủ nhiệm|Giáo viên phụ)$",
                message = "Vai trò phải là Giáo viên chủ nhiệm hoặc Giáo viên phụ") String vaiTroLop) {
}
