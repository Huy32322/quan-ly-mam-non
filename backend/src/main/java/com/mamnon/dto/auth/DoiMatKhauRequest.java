package com.mamnon.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DoiMatKhauRequest(
        @NotBlank(message = "Vui lòng nhập mật khẩu hiện tại") String matKhauCu,
        @NotBlank(message = "Vui lòng nhập mật khẩu mới")
        @Size(min = MatKhauRules.TOI_THIEU, max = MatKhauRules.TOI_DA, message = MatKhauRules.DO_DAI_MSG) String matKhauMoi) {
}
