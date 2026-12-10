package com.mamnon.dto.thongbao;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Một đợt gửi thông báo (các dòng ThongBao cùng MaDotGui): thống kê số người nhận / đã đọc.
 * soTieuDe &gt; 1: đợt gửi thư riêng mỗi người một nội dung (VD điểm danh), tieuDe chỉ là 1 mẫu.
 */
public record DotGuiDto(UUID maDotGui, String tieuDe, String loaiThongBao,
                        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime ngayTao,
                        long soNguoiNhan, long soDaDoc, String tenLop, String tenKhoi,
                        long soGiaoVien, long soPhuHuynh, long soTieuDe) {
}
