package com.mamnon.dto.hocphi;

import java.time.LocalDate;
import java.util.List;

/**
 * Hóa đơn 1 tháng: tổng hợp theo từng lớp của năm học chứa tháng đó + danh sách hóa đơn (lọc theo lớp nếu có).
 * chotDuoc / lyDoKhongChot: tháng tương lai hoặc ngoài năm học thì không chốt sổ được.
 * thangHienTai: tháng chưa kết thúc (số ngày ăn mới tính đến hôm nay, có thể chốt lại sau).
 * hanMacDinh: hạn thanh toán gợi ý cho lần chốt sổ.
 */
public record BangHoaDonThangDto(int thang, int nam, Integer maLop, boolean chotDuoc, String lyDoKhongChot,
                                 boolean thangHienTai, LocalDate hanMacDinh, List<TongHopLopDto> dsLop,
                                 List<HoaDonDto> ds) {
}
