package com.mamnon.dto.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Tạo/sửa giáo viên. tenDangNhap + matKhau chỉ dùng khi tạo (sửa thì bỏ qua);
 * matKhau để trống => hệ thống sinh mật khẩu tạm và trả về 01 lần.
 */
public record GiaoVienRequest(
        @Pattern(regexp = TaiKhoanRules.TEN_DANG_NHAP, message = TaiKhoanRules.TEN_DANG_NHAP_MSG) String tenDangNhap,
        @Size(min = 6, max = 100, message = "Mật khẩu từ 6 đến 100 ký tự") String matKhau,
        @NotBlank(message = "Vui lòng nhập họ tên") @Size(max = 100, message = "Họ tên tối đa 100 ký tự") String hoTen,
        @NotNull(message = "Vui lòng nhập ngày sinh") @Past(message = "Ngày sinh phải trước hôm nay") LocalDate ngaySinh,
        @NotBlank(message = "Vui lòng chọn giới tính")
        @Pattern(regexp = TaiKhoanRules.GIOI_TINH, message = TaiKhoanRules.GIOI_TINH_MSG) String gioiTinh,
        @Size(max = 100, message = "Chuyên môn tối đa 100 ký tự") String chuyenMon,
        @NotNull(message = "Vui lòng nhập ngày vào làm")
        @PastOrPresent(message = "Ngày vào làm không được ở tương lai") LocalDate ngayVaoLam,
        @Email(message = "Email không hợp lệ") @Size(max = 100, message = "Email tối đa 100 ký tự") String email,
        @NotBlank(message = "Vui lòng nhập số điện thoại")
        @Pattern(regexp = TaiKhoanRules.SO_DIEN_THOAI, message = TaiKhoanRules.SO_DIEN_THOAI_MSG) String soDienThoai) {
}
