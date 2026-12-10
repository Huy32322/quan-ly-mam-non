package com.mamnon.dto.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Tạo/sửa phụ huynh. tenDangNhap + matKhau chỉ dùng khi tạo (sửa thì bỏ qua);
 * matKhau để trống => hệ thống sinh mật khẩu tạm và trả về 01 lần.
 */
public record PhuHuynhRequest(
        @Pattern(regexp = TaiKhoanRules.TEN_DANG_NHAP, message = TaiKhoanRules.TEN_DANG_NHAP_MSG) String tenDangNhap,
        @Size(min = 6, max = 100, message = "Mật khẩu từ 6 đến 100 ký tự") String matKhau,
        @NotBlank(message = "Vui lòng nhập họ tên") @Size(max = 100, message = "Họ tên tối đa 100 ký tự") String hoTen,
        @NotBlank(message = "Vui lòng nhập quan hệ với trẻ") @Size(max = 30, message = "Quan hệ tối đa 30 ký tự") String quanHeVoiTre,
        @Size(max = 100, message = "Nghề nghiệp tối đa 100 ký tự") String ngheNghiep,
        @NotBlank(message = "Vui lòng nhập địa chỉ") @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự") String diaChi,
        @Email(message = "Email không hợp lệ") @Size(max = 100, message = "Email tối đa 100 ký tự") String email,
        @NotBlank(message = "Vui lòng nhập số điện thoại")
        @Pattern(regexp = TaiKhoanRules.SO_DIEN_THOAI, message = TaiKhoanRules.SO_DIEN_THOAI_MSG) String soDienThoai) {
}
