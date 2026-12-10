package com.mamnon.dto.hocphi;

import java.math.BigDecimal;
import java.util.List;

/** Học phí của 1 trẻ cho phụ huynh: mọi hóa đơn (mới nhất trước) + tổng còn phải đóng. */
public record HocPhiCuaConDto(Integer maTre, String hoTen, BigDecimal tongConNo, int soQuaHan, List<HoaDonDto> ds) {
}
