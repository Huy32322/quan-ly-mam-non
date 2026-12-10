package com.mamnon.dto.solienlac;

import java.time.LocalDate;
import java.util.List;

/** Sổ liên lạc cả lớp trong 1 ngày. duocSua=false kèm lyDoKhongSua khi ngày đã quá hạn / ngày tương lai. */
public record SoLienLacLopDto(Integer maLop, String tenLop, LocalDate ngay, boolean duocSua, String lyDoKhongSua,
                              long daGhi, List<DongSoLienLacDto> ds) {
}
