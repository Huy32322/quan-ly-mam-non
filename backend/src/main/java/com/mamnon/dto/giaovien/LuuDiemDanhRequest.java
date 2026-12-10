package com.mamnon.dto.giaovien;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Lưu điểm danh đến (nhiều trẻ một lần, có thể chỉ gửi các trẻ vừa thay đổi).
 * gioDen bỏ trống: hôm nay thì lấy giờ hiện tại, giữ giờ cũ nếu đã có. coAnBanTru bỏ trống = có ăn.
 */
public record LuuDiemDanhRequest(
        @NotNull(message = "Vui lòng chọn ngày") LocalDate ngay,
        @NotEmpty(message = "Chưa có trẻ nào được điểm danh") @Size(max = 100, message = "Tối đa 100 trẻ mỗi lần")
        List<@Valid Muc> ds) {

    public static final String TRANG_THAI = "Có mặt|Vắng có phép|Vắng không phép";

    public record Muc(
            @NotNull(message = "Thiếu mã trẻ") Integer maTre,
            @NotBlank(message = "Vui lòng chọn trạng thái")
            @Pattern(regexp = TRANG_THAI, message = "Trạng thái phải là Có mặt, Vắng có phép hoặc Vắng không phép")
            String trangThai,
            LocalTime gioDen,
            Boolean coAnBanTru) {
    }
}
