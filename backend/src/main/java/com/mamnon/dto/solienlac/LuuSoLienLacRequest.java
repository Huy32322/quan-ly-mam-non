package com.mamnon.dto.solienlac;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/** Ghi sổ liên lạc nhiều trẻ một lần (chỉ gửi các trẻ vừa sửa). Ô để trống = xóa nội dung ô đó. */
public record LuuSoLienLacRequest(
        @NotNull(message = "Vui lòng chọn ngày") LocalDate ngay,
        @NotEmpty(message = "Chưa có trẻ nào được ghi") @Size(max = 100, message = "Tối đa 100 trẻ mỗi lần")
        List<@Valid Muc> ds) {

    public record Muc(
            @NotNull(message = "Thiếu mã trẻ") Integer maTre,
            @Size(max = 100, message = "Tình trạng ăn tối đa 100 ký tự") String tinhTrangAn,
            @Size(max = 100, message = "Tình trạng ngủ tối đa 100 ký tự") String tinhTrangNgu,
            @Size(max = 100, message = "Tình trạng vệ sinh tối đa 100 ký tự") String tinhTrangVeSinh,
            @Size(max = 1000, message = "Nhận xét tối đa 1000 ký tự") String nhanXetGiaoVien) {
    }
}
