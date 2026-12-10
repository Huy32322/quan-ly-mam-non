package com.mamnon.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** dinhDanh: tên đăng nhập HOẶC số điện thoại. */
public record DangNhapRequest(
        @NotBlank(message = "Vui lòng nhập tên đăng nhập hoặc số điện thoại")
        @Size(max = 50, message = "Tên đăng nhập tối đa 50 ký tự")
        String dinhDanh,

        @NotBlank(message = "Vui lòng nhập mật khẩu")
        @Size(max = 100, message = "Mật khẩu tối đa 100 ký tự")
        String matKhau) {
}
