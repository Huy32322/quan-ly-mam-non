package com.mamnon.dto.giaovien;

import java.time.LocalDate;
import java.util.List;

/**
 * Bảng điểm danh của lớp trong 1 ngày.
 * choPhepSua = false kèm lyDoKhongSua khi ngày ở tương lai, quá hạn sửa hoặc ngoài năm học.
 */
public record DiemDanhNgayDto(Integer maLop, String tenLop, LocalDate ngay, boolean choPhepSua, String lyDoKhongSua,
                              long coMat, long vangCoPhep, long vangKhongPhep, long chuaDiemDanh,
                              List<DongDiemDanhDto> ds) {
}
