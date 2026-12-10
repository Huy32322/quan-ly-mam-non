package com.mamnon.dto.thanhtoan;

import jakarta.validation.constraints.Size;

/** Thu tiền mặt tại văn phòng: số tiền luôn bằng tổng hóa đơn (không thu từng phần). */
public record ThuTienMatRequest(@Size(max = 255, message = "Ghi chú tối đa 255 ký tự") String ghiChu) {
}
