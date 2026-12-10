package com.mamnon.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** dinhDanh: tên đăng nhập, số điện thoại hoặc email của tài khoản. */
public record QuenMatKhauRequest(
        @NotBlank(message = "Vui lòng nhập tên đăng nhập, số điện thoại hoặc email")
        @Size(max = 100, message = "Thông tin quá dài") String dinhDanh) {
}
