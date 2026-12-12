package com.mamnon.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * dinhDanh: tên đăng nhập HOẶC số điện thoại.
 * ghiNho: "Ghi nhớ đăng nhập". false => cookie refresh chỉ sống tới khi đóng trình duyệt;
 * null (client cũ không gửi) hoặc true => giữ phiên 7 ngày như trước.
 */
public record DangNhapRequest(
        @NotBlank(message = "Vui lòng nhập tên đăng nhập hoặc số điện thoại")
        @Size(max = 50, message = "Tên đăng nhập tối đa 50 ký tự")
        String dinhDanh,

        @NotBlank(message = "Vui lòng nhập mật khẩu")
        @Size(max = 100, message = "Mật khẩu tối đa 100 ký tự")
        String matKhau,

        Boolean ghiNho) {

    public boolean coGhiNho() {
        return !Boolean.FALSE.equals(ghiNho);
    }
}
