package com.mamnon.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Đổi trạng thái học cho một hoặc nhiều trẻ (bảo lưu, tốt nghiệp, đi học lại). */
public record TrangThaiHocRequest(
        @NotEmpty(message = "Vui lòng chọn trẻ") @Size(max = 200, message = "Tối đa 200 trẻ mỗi lần") List<Integer> dsMaTre,
        @NotBlank(message = "Vui lòng chọn trạng thái")
        @Pattern(regexp = "^(Đang học|Bảo lưu|Đã tốt nghiệp)$",
                message = "Trạng thái phải là Đang học, Bảo lưu hoặc Đã tốt nghiệp") String trangThaiHoc) {
}
