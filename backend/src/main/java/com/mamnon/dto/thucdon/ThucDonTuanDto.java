package com.mamnon.dto.thucdon;

import com.mamnon.dto.publicsite.KhoiLopDto;

import java.time.LocalDate;
import java.util.List;

/** Thực đơn 1 tuần (thứ 2 - thứ 6) của mọi khối, cho admin. suaDuoc: tuần còn ngày chưa qua. */
public record ThucDonTuanDto(LocalDate tuNgay, LocalDate denNgay, boolean suaDuoc, List<KhoiLopDto> dsKhoi,
                             List<ThucDonDto> ds) {
}
