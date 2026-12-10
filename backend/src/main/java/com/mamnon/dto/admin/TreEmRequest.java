package com.mamnon.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Tạo / sửa hồ sơ trẻ. Mã học sinh do hệ thống sinh. Trạng thái học đổi qua API riêng.
 * boQuaCanhBaoTuoi: admin đã xác nhận xếp trẻ vào lớp lệch độ tuổi.
 */
public record TreEmRequest(
        @NotBlank(message = "Vui lòng nhập họ tên") @Size(max = 100, message = "Họ tên tối đa 100 ký tự") String hoTen,
        @Size(max = 50, message = "Bí danh tối đa 50 ký tự") String biDanh,
        @NotNull(message = "Vui lòng nhập ngày sinh") @Past(message = "Ngày sinh phải trước hôm nay") LocalDate ngaySinh,
        @NotBlank(message = "Vui lòng chọn giới tính")
        @Pattern(regexp = TaiKhoanRules.GIOI_TINH, message = TaiKhoanRules.GIOI_TINH_MSG) String gioiTinh,
        @Size(max = 500, message = "Tiền sử dị ứng tối đa 500 ký tự") String tienSuDiUng,
        @Size(max = 500, message = "Người đưa đón tối đa 500 ký tự") String nguoiDuaDonChoPhep,
        @NotNull(message = "Vui lòng chọn phụ huynh") Integer maPhuHuynh,
        @NotNull(message = "Vui lòng chọn lớp") Integer maLop,
        Boolean boQuaCanhBaoTuoi) {

    /** Không gửi = chưa xác nhận (Jackson 3 báo lỗi nếu thiếu giá trị cho kiểu boolean nguyên thủy). */
    public TreEmRequest {
        boQuaCanhBaoTuoi = Boolean.TRUE.equals(boQuaCanhBaoTuoi);
    }
}
