package com.mamnon.dto.thongbao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Tin đăng trang chủ (công khai, ai cũng xem được). */
public record TinTucRequest(
        @NotBlank(message = "Vui lòng nhập tiêu đề") @Size(max = 200, message = "Tiêu đề tối đa 200 ký tự") String tieuDe,
        @NotBlank(message = "Vui lòng nhập nội dung") @Size(max = 10000, message = "Nội dung tối đa 10000 ký tự") String noiDung) {
}
