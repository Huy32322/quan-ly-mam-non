package com.mamnon.dto.solienlac;

import com.mamnon.dto.giaovien.TreTrongLopDto;

/** 1 dòng trong màn ghi sổ liên lạc của giáo viên: trẻ + điểm danh ngày đó (null = chưa) + sổ (null = chưa ghi). */
public record DongSoLienLacDto(TreTrongLopDto tre, String trangThaiDiemDanh, SoLienLacDto nhatKy) {
}
