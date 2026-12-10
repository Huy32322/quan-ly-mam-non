package com.mamnon.dto.thucdon;

import java.time.LocalDate;
import java.util.List;

/** Thực đơn tuần theo khối của lớp con đang học, kèm dị ứng để nhắc phụ huynh. */
public record ThucDonCuaConDto(LocalDate tuNgay, LocalDate denNgay, String tenKhoi, String tienSuDiUng,
                               List<ThucDonDto> ds) {
}
