package com.mamnon.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DatLaiMatKhauRequest(
        @NotBlank(message = "Vui lòng nhập tên đăng nhập, số điện thoại hoặc email")
        @Size(max = 100, message = "Thông tin quá dài") String dinhDanh,
        @NotBlank(message = "Vui lòng nhập mã xác nhận")
        @Pattern(regexp = "^\\d{6}$", message = "Mã xác nhận gồm 6 chữ số") String maOtp,
        @NotBlank(message = "Vui lòng nhập mật khẩu mới")
        @Size(min = MatKhauRules.TOI_THIEU, max = MatKhauRules.TOI_DA, message = MatKhauRules.DO_DAI_MSG) String matKhauMoi) {
}
