package com.mamnon.dto.thongbao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Admin gửi thông báo nội bộ.
 *
 * @param phamVi   TOAN_TRUONG | KHOI (cần maKhoi) | LOP (cần maLop)
 * @param doiTuong PHU_HUYNH | GIAO_VIEN | TAT_CA
 */
public record GuiThongBaoRequest(
        @NotBlank(message = "Vui lòng nhập tiêu đề") @Size(max = 200, message = "Tiêu đề tối đa 200 ký tự") String tieuDe,
        @NotBlank(message = "Vui lòng nhập nội dung") @Size(max = 4000, message = "Nội dung tối đa 4000 ký tự") String noiDung,
        @NotNull(message = "Vui lòng chọn phạm vi gửi")
        @Pattern(regexp = "TOAN_TRUONG|KHOI|LOP", message = "Phạm vi gửi không hợp lệ") String phamVi,
        Integer maKhoi,
        Integer maLop,
        @NotNull(message = "Vui lòng chọn người nhận")
        @Pattern(regexp = "PHU_HUYNH|GIAO_VIEN|TAT_CA", message = "Người nhận không hợp lệ") String doiTuong) {
}
