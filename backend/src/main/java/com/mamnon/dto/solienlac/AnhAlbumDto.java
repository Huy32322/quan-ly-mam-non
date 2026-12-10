package com.mamnon.dto.solienlac;

import java.time.LocalDate;

/** 1 ảnh trong album của trẻ (lấy từ sổ liên lạc các ngày). */
public record AnhAlbumDto(String url, LocalDate ngay, Integer maNhatKy) {
}
