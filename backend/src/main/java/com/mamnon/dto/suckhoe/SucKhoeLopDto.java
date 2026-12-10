package com.mamnon.dto.suckhoe;

import java.time.LocalDate;
import java.util.List;

/** Bảng đo sức khỏe cả lớp trong 1 ngày. duocSua=false kèm lyDoKhongSua (ngày tương lai / quá 7 ngày). */
public record SucKhoeLopDto(Integer maLop, String tenLop, LocalDate ngay, boolean duocSua, String lyDoKhongSua,
                            long daDo, List<DongSucKhoeDto> ds) {
}
