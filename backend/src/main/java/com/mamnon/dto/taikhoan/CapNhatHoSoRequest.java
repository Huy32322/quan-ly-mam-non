package com.mamnon.dto.taikhoan;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Người dùng tự sửa: email (dùng để nhận mã quên mật khẩu; để trống = bỏ email).
 * Phụ huynh sửa thêm địa chỉ, nghề nghiệp. Họ tên, SĐT (dùng để đăng nhập) do nhà trường quản lý.
 */
public record CapNhatHoSoRequest(
        @Pattern(regexp = "^\\s*$|^\\s*[^@\\s]+@[^@\\s]+\\.[^@\\s]+\\s*$", message = "Email không hợp lệ")
        @Size(max = 100, message = "Email tối đa 100 ký tự") String email,
        @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự") String diaChi,
        @Size(max = 100, message = "Nghề nghiệp tối đa 100 ký tự") String ngheNghiep) {
}
