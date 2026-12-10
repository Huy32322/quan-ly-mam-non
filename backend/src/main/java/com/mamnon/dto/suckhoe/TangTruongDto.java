package com.mamnon.dto.suckhoe;

import java.time.LocalDate;
import java.util.List;

/** Lịch sử đo của 1 trẻ (cũ trước), để phụ huynh xem biểu đồ tăng trưởng. */
public record TangTruongDto(Integer maTre, String hoTen, String gioiTinh, LocalDate ngaySinh, List<SoDoDto> ds) {
}
